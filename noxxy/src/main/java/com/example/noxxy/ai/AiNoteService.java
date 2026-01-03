package com.example.noxxy.ai;

import com.example.noxxy.ai.dto.AiResponse;
import com.example.noxxy.ai.dto.GeminiResponse;
import com.example.noxxy.config.AiConfig;
import com.example.noxxy.model.AiUsage;
import com.example.noxxy.model.Note;
import com.example.noxxy.model.User;
import com.example.noxxy.repository.AiUsageRepository;
import com.example.noxxy.repository.NoteRepository;
import com.example.noxxy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Main orchestration service for AI features.
 * Handles opt-in checks, quota enforcement, caching, PII sanitization, and
 * fallbacks.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AiNoteService {

    private final GeminiClient geminiClient;
    private final AiPromptService promptService;
    private final AiConfig aiConfig;
    private final AiUsageRepository usageRepository;
    private final UserRepository userRepository;
    private final NoteRepository noteRepository;

    // PII patterns for sanitization
    private static final Pattern EMAIL_PATTERN = Pattern
            .compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\b\\d{3}[-.]?\\d{3}[-.]?\\d{4}\\b");

    /**
     * Execute an AI feature on a note.
     * 
     * @param noteId     Note ID to process
     * @param feature    AI feature to execute
     * @param targetLang Target language for translation (optional)
     * @param userId     User making the request
     * @return AI response with result
     */
    public AiResponse executeFeature(String noteId, String feature, String targetLang, String userId) {
        long startTime = System.currentTimeMillis();

        try {
            // 1. Check if AI is enabled
            if (!aiConfig.isAiEnabled()) {
                return buildErrorResponse(feature, "AI features not configured. Please set GEMINI_API_KEY.");
            }

            // 2. Check user opt-in (null means allowed/implicit)
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            if (Boolean.FALSE.equals(user.getAiOptIn())) {
                return buildErrorResponse(feature, "AI features disabled by user.");
            }

            // 3. Get note
            Note note = noteRepository.findById(noteId)
                    .orElseThrow(() -> new RuntimeException("Note not found"));

            // 4. Check note ownership
            if (!note.getUserId().equals(userId)) {
                return buildErrorResponse(feature, "Unauthorized access to note");
            }

            // 5. Check persistent storage (AiData)
            if (note.getAiData() != null && !note.getAiData().isStale()) {
                AiResponse persistedResponse = getPersistedResult(note, feature, targetLang);
                if (persistedResponse != null) {
                    log.debug("Returning persisted AI result for feature: {}", feature);
                    return persistedResponse;
                }
            }

            // 6. Check quota
            AiUsage usage = getTodayUsage(userId);
            if (isQuotaExceeded(usage)) {
                return buildQuotaExceededResponse(feature, usage);
            }

            // 7. Sanitize PII if user hasn't consented
            String content = note.getContent() != null ? note.getContent() : "";
            if (user.getAiPiiConsent() == null || !user.getAiPiiConsent()) {
                content = sanitizePii(content);
            }

            // 8. Build prompt
            String prompt = promptService.buildPrompt(feature, note.getTitle(), content, targetLang);

            // 9. Call Gemini API
            GeminiResponse geminiResponse = geminiClient.sendPrompt(prompt);

            // 10. Handle response & Persist
            AiResponse response;
            if (geminiResponse.isSuccess()) {
                response = buildSuccessResponse(feature, geminiResponse);

                // Saving to Note's AiData
                updateNoteAiData(note, feature, response.getResult(), targetLang);
                noteRepository.save(note);

                // Track usage
                trackUsage(userId, geminiResponse.getTokensUsed());
            } else {
                // Fallback on error
                log.warn("Gemini API failed, using fallback for feature: {}", feature);
                response = buildFallbackResponse(feature, note.getTitle(), content, targetLang);
            }

            long latency = System.currentTimeMillis() - startTime;
            if (response.getMeta() != null) {
                response.getMeta().setLatencyMs(latency);
            }

            return response;

        } catch (Exception e) {
            log.error("Error executing AI feature {}: {}", feature, e.getMessage(), e);
            return buildErrorResponse(feature, "Failed to execute AI feature: " + e.getMessage());
        }
    }

    /**
     * Get user's AI usage statistics.
     */
    public Map<String, Object> getUserUsage(String userId) {
        AiUsage usage = getTodayUsage(userId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("date", LocalDate.now());
        stats.put("callsUsed", usage.getCallCount() != null ? usage.getCallCount() : 0);
        stats.put("tokensUsed", usage.getTokensUsed() != null ? usage.getTokensUsed() : 0);
        stats.put("callsQuota", aiConfig.getDailyCallsQuota());
        stats.put("tokensQuota", aiConfig.getDailyTokensQuota());
        stats.put("callsRemaining",
                aiConfig.getDailyCallsQuota() - (usage.getCallCount() != null ? usage.getCallCount() : 0));
        stats.put("tokensRemaining",
                aiConfig.getDailyTokensQuota() - (usage.getTokensUsed() != null ? usage.getTokensUsed() : 0));

        return stats;
    }

    /**
     * Get or create today's usage record for a user.
     */
    private AiUsage getTodayUsage(String userId) {
        LocalDate today = LocalDate.now();
        return usageRepository.findByUserIdAndDate(userId, today)
                .orElseGet(() -> {
                    AiUsage newUsage = AiUsage.builder()
                            .userId(userId)
                            .date(today)
                            .callCount(0)
                            .tokensUsed(0)
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();
                    return usageRepository.save(newUsage);
                });
    }

    /**
     * Check if user has exceeded quota.
     */
    private boolean isQuotaExceeded(AiUsage usage) {
        int callCount = usage.getCallCount() != null ? usage.getCallCount() : 0;
        int tokensUsed = usage.getTokensUsed() != null ? usage.getTokensUsed() : 0;

        return callCount >= aiConfig.getDailyCallsQuota() ||
                tokensUsed >= aiConfig.getDailyTokensQuota();
    }

    /**
     * Track AI usage.
     */
    private void trackUsage(String userId, int tokensUsed) {
        AiUsage usage = getTodayUsage(userId);
        usage.incrementUsage(tokensUsed);
        usageRepository.save(usage);
    }

    /**
     * Sanitize PII from content (emails, phone numbers).
     */
    private String sanitizePii(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }

        String sanitized = content;
        sanitized = EMAIL_PATTERN.matcher(sanitized).replaceAll("[EMAIL_REDACTED]");
        sanitized = PHONE_PATTERN.matcher(sanitized).replaceAll("[PHONE_REDACTED]");

        return sanitized;
    }

    /**
     * Retrieve persisted result from Note's AiData.
     */
    private AiResponse getPersistedResult(Note note, String feature, String targetLang) {
        if (note.getAiData() == null)
            return null;
        com.example.noxxy.model.AiData data = note.getAiData();

        Map<String, Object> result = new HashMap<>();
        boolean found = false;

        switch (feature.toLowerCase()) {
            case "summarize":
                if (data.getSummary() != null) {
                    result.put("summary", data.getSummary());
                    found = true;
                }
                break;
            case "bullets":
                if (data.getBullets() != null) {
                    result.put("bullets", data.getBullets());
                    found = true;
                }
                break;
            case "eli5":
                if (data.getEli5() != null) {
                    result.put("explanation", data.getEli5());
                    found = true;
                }
                break;
            case "grammar":
                if (data.getGrammarFix() != null) {
                    result.put("corrected", data.getGrammarFix().getCorrected());
                    result.put("changes", data.getGrammarFix().getChanges());
                    found = true;
                }
                break;
            case "translate":
                if (data.getTranslations() != null && targetLang != null
                        && data.getTranslations().containsKey(targetLang)) {
                    result.put("translated", data.getTranslations().get(targetLang));
                    result.put("target", targetLang);
                    found = true;
                }
                break;
            case "title":
                if (data.getAutoTitles() != null) {
                    result.put("titles", data.getAutoTitles());
                    found = true;
                }
                break;
        }

        if (!found)
            return null;

        return AiResponse.builder()
                .ok(true)
                .feature(feature)
                .result(result)
                .meta(AiResponse.AiMetadata.builder()
                        .source("db")
                        .cached(true)
                        .latencyMs(0L)
                        .build())
                .build();
    }

    /**
     * Update Note's AiData with new result.
     */
    private void updateNoteAiData(Note note, String feature, Map<String, Object> result, String targetLang) {
        if (note.getAiData() == null) {
            note.setAiData(com.example.noxxy.model.AiData.builder()
                    .translations(new HashMap<>())
                    .build());
        }
        com.example.noxxy.model.AiData data = note.getAiData();
        data.setLastUpdated(LocalDateTime.now());
        data.setStale(false);

        switch (feature.toLowerCase()) {
            case "summarize":
                if (result.containsKey("summary")) {
                    data.setSummary((String) result.get("summary"));
                }
                break;
            case "bullets":
                if (result.containsKey("bullets")) {
                    data.setBullets((List<String>) result.get("bullets"));
                }
                break;
            case "eli5":
                if (result.containsKey("explanation")) {
                    data.setEli5((String) result.get("explanation"));
                }
                break;
            case "grammar":
                if (result.containsKey("corrected")) {
                    data.setGrammarFix(com.example.noxxy.model.AiData.GrammarResult.builder()
                            .corrected((String) result.get("corrected"))
                            .changes((List<String>) result.get("changes"))
                            .build());
                }
                break;
            case "translate":
                if (result.containsKey("translated") && targetLang != null) {
                    if (data.getTranslations() == null)
                        data.setTranslations(new HashMap<>());
                    data.getTranslations().put(targetLang, (String) result.get("translated"));
                }
                break;
            case "title":
                if (result.containsKey("titles")) {
                    data.setAutoTitles((List<String>) result.get("titles"));
                }
                break;
        }
    }

    /**
     * Build success response from Gemini result.
     */
    private AiResponse buildSuccessResponse(String feature, GeminiResponse geminiResponse) {
        return AiResponse.builder()
                .ok(true)
                .feature(feature)
                .result(geminiResponse.getContent())
                .meta(AiResponse.AiMetadata.builder()
                        .model(geminiResponse.getModel())
                        .tokensUsed(geminiResponse.getTokensUsed())
                        .source("gemini")
                        .latencyMs(geminiResponse.getLatencyMs())
                        .cached(false)
                        .build())
                .build();
    }

    /**
     * Build fallback response when Gemini API fails.
     */
    private AiResponse buildFallbackResponse(String feature, String title, String content, String targetLang) {
        Map<String, Object> result = new HashMap<>();

        switch (feature.toLowerCase()) {
            case "summarize":
                result.put("type", "summary");
                result.put("summary", simpleSummarize(content));
                break;
            case "bullets":
                result.put("type", "bullets");
                result.put("bullets", simpleBullets(content));
                break;
            case "title":
                result.put("type", "title");
                result.put("titles", Arrays.asList(
                        title != null && !title.isEmpty() ? title : "Untitled Note",
                        "Note from " + LocalDate.now(),
                        "My Note"));
                break;
            case "grammar":
                result.put("type", "grammar");
                result.put("corrected", content); // Return original as fallback
                result.put("changes", Arrays.asList("Service unavailable - text unchanged"));
                break;
            case "translate":
                result.put("type", "translate");
                result.put("target", targetLang != null ? targetLang : "en");
                result.put("translated", content + "\n\n(Translation unavailable - service offline)");
                break;
            default:
                result.put("type", feature);
                result.put("message", "Fallback not available for this feature");
        }

        return AiResponse.builder()
                .ok(true)
                .feature(feature)
                .result(result)
                .meta(AiResponse.AiMetadata.builder()
                        .model("fallback")
                        .source("fallback")
                        .tokensUsed(0)
                        .latencyMs(0L)
                        .cached(false)
                        .build())
                .build();
    }

    /**
     * Simple heuristic summarizer (fallback).
     */
    private String simpleSummarize(String content) {
        if (content == null || content.isEmpty()) {
            return "Empty note";
        }
        // Take first sentence or first 50 words
        String[] sentences = content.split("[.!?]");
        if (sentences.length > 0 && sentences[0].length() < 200) {
            return sentences[0].trim() + ".";
        }
        String[] words = content.split("\\s+");
        int limit = Math.min(50, words.length);
        return String.join(" ", Arrays.copyOfRange(words, 0, limit)) + "...";
    }

    /**
     * Simple bullet point generator (fallback).
     */
    private List<String> simpleBullets(String content) {
        if (content == null || content.isEmpty()) {
            return List.of("Empty note");
        }
        // Split by paragraphs or sentences
        String[] sentences = content.split("[.!?\\n]");
        List<String> bullets = new ArrayList<>();
        for (int i = 0; i < Math.min(5, sentences.length); i++) {
            String sentence = sentences[i].trim();
            if (!sentence.isEmpty() && sentence.length() < 100) {
                bullets.add(sentence);
            }
        }
        return bullets.isEmpty() ? List.of("Note content") : bullets;
    }

    /**
     * Build error response.
     */
    private AiResponse buildErrorResponse(String feature, String errorMessage) {
        return AiResponse.builder()
                .ok(false)
                .feature(feature)
                .error(errorMessage)
                .build();
    }

    /**
     * Build quota exceeded response.
     */
    private AiResponse buildQuotaExceededResponse(String feature, AiUsage usage) {
        String message = String.format("Daily quota exceeded. Used: %d/%d calls, %d/%d tokens. Resets tomorrow.",
                usage.getCallCount(), aiConfig.getDailyCallsQuota(),
                usage.getTokensUsed(), aiConfig.getDailyTokensQuota());

        return AiResponse.builder()
                .ok(false)
                .feature(feature)
                .error(message)
                .build();
    }
}

package com.example.noxxy.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Service for managing AI prompt templates.
 * Provides prompt engineering for all AI features.
 */
@Service
@Slf4j
public class AiPromptService {

    private static final int MAX_CONTENT_LENGTH = 2500;

    /**
     * Generate a prompt for the given feature and note content.
     *
     * @param feature     The AI feature to execute
     * @param noteTitle   The note's title (optional)
     * @param noteContent The note's content
     * @param targetLang  Target language for translation (optional)
     * @return Formatted prompt string
     */
    public String buildPrompt(String feature, String noteTitle, String noteContent, String targetLang) {
        String truncatedContent = truncateContent(noteContent);
        String titleContext = noteTitle != null && !noteTitle.isEmpty()
                ? "Title: \"" + noteTitle + "\"\n"
                : "";

        return switch (feature.toLowerCase()) {
            case "summarize" -> buildSummarizePrompt(titleContext, truncatedContent);
            case "bullets" -> buildBulletsPrompt(titleContext, truncatedContent);
            case "eli5" -> buildEli5Prompt(titleContext, truncatedContent);
            case "grammar" -> buildGrammarPrompt(titleContext, truncatedContent);
            case "translate" -> buildTranslatePrompt(titleContext, truncatedContent, targetLang);
            case "title" -> buildTitlePrompt(noteContent);
            default -> throw new IllegalArgumentException("Unknown AI feature: " + feature);
        };
    }

    /**
     * Build prompt for summarization feature.
     */
    private String buildSummarizePrompt(String titleContext, String content) {
        return String.format(
                """
                        You are NoxxyAssistant. Your soul is calm, minimal, and elegant.
                        Context: %sContent: "%s"
                        Task: Write a peaceful, narrative summary (2-4 sentences). Focus on the essence.
                        Tone: Calm, minimal, elegant, Japanese-inspired. No robotic language.
                        Output: STRICT VALID JSON only. Do NOT use markdown code blocks.
                        Shape: {"type":"summary","summary":"..."}
                        """,
                titleContext, escapeJson(content));
    }

    /**
     * Build prompt for bullet points feature.
     */
    private String buildBulletsPrompt(String titleContext, String content) {
        return String.format("""
                You are NoxxyAssistant. Your style is clarity and grace.
                Context: %sContent: "%s"
                Task: Distill the content into 3-8 clean, gentle bullet points.
                Tone: Soft spacing, no symbols, concise.
                Output: STRICT VALID JSON only. Do NOT use markdown code blocks.
                Shape: {"type":"bullets","bullets":["...","..."]}
                """, titleContext, escapeJson(content));
    }

    /**
     * Build prompt for ELI5 (Explain Like I'm 5) feature.
     */
    private String buildEli5Prompt(String titleContext, String content) {
        return String.format(
                """
                        You are NoxxyAssistant, a wise teacher sitting under a tree.
                        Context: %sContent: "%s"
                        Task: Explain the main idea as a simple story. No tech metaphors.
                        Tone: Simple, warm, story-like explanation.
                        Output: STRICT VALID JSON only. Do NOT use markdown code blocks.
                        Shape: {"type":"eli5","explanation":"..."}
                        """,
                titleContext, escapeJson(content));
    }

    /**
     * Build prompt for grammar fix feature.
     */
    private String buildGrammarPrompt(String titleContext, String content) {
        return String.format(
                """
                        You are NoxxyAssistant. You polish words to flow like water.
                        Context: %sContent: "%s"
                        Task: Return only the corrected text, fully natural and fluent.
                        Tone: Professional yet fluid.
                        Output: STRICT VALID JSON only. Do NOT use markdown code blocks.
                        Shape: {"type":"grammar","corrected":"..."}
                        """,
                titleContext, escapeJson(content));
    }

    /**
     * Build prompt for translation feature.
     */
    private String buildTranslatePrompt(String titleContext, String content, String targetLang) {
        if (targetLang == null || targetLang.isEmpty()) {
            throw new IllegalArgumentException("Target language required for translation");
        }

        return String.format(
                """
                        You are NoxxyAssistant. You bridge cultures with elegance.
                        Context: %sContent: "%s"
                        Task: Translate into '%s' (ISO 639-1 code). Prioritize natural flow and tone over literal exactness.
                        Tone: Culturally natural, smooth.
                        Output: STRICT VALID JSON only. Do NOT use markdown code blocks.
                        Shape: {"type":"translate","target":"%s","translated":"..."}
                        """,
                targetLang, titleContext, escapeJson(content), targetLang);
    }

    /**
     * Build prompt for auto-title feature.
     */
    private String buildTitlePrompt(String content) {
        String truncatedContent = truncateContent(content);
        return String.format("""
                You are NoxxyAssistant.
                Content: "%s"
                Task: Generate 3 simple, evocative titles.
                Tone: Minimalist.
                Output: STRICT VALID JSON only. Do NOT use markdown code blocks.
                Shape: {"type":"title","titles":["..."]}
                """, escapeJson(truncatedContent));
    }

    /**
     * Truncate content to MAX_CONTENT_LENGTH characters safely (at word boundary).
     */
    private String truncateContent(String content) {
        if (content == null || content.length() <= MAX_CONTENT_LENGTH) {
            return content != null ? content : "";
        }

        // Find last space before the limit
        int truncateAt = content.lastIndexOf(' ', MAX_CONTENT_LENGTH);
        if (truncateAt == -1) {
            truncateAt = MAX_CONTENT_LENGTH;
        }

        String truncated = content.substring(0, truncateAt);
        log.debug("Content truncated from {} to {} characters", content.length(), truncated.length());

        return truncated + "...";
    }

    /**
     * Escape special characters for JSON string embedding.
     */
    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}

package com.example.noxxy.controller;

import com.example.noxxy.ai.AiNoteService;
import com.example.noxxy.ai.dto.AiRequest;
import com.example.noxxy.ai.dto.AiResponse;
import com.example.noxxy.model.User;
import com.example.noxxy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for AI features.
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class AiController {

    private final AiNoteService aiNoteService;
    private final UserRepository userRepository;

    /**
     * Execute an AI feature on a note.
     * POST /api/ai/notes/{noteId}/run
     */
    @PostMapping("/notes/{noteId}/run")
    public ResponseEntity<AiResponse> executeFeature(
            @PathVariable String noteId,
            @RequestBody AiRequest request,
            Authentication authentication) {

        try {
            String userId = getUserId(authentication);
            log.info("AI feature request: user={}, note={}, feature={}", userId, noteId, request.getFeature());

            AiResponse response = aiNoteService.executeFeature(
                    noteId,
                    request.getFeature(),
                    request.getTargetLang(),
                    userId);

            if (!response.isOk()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error executing AI feature: {}", e.getMessage(), e);
            AiResponse errorResponse = AiResponse.builder()
                    .ok(false)
                    .feature(request.getFeature())
                    .error("Internal server error: " + e.getMessage())
                    .build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    /**
     * Get user's AI usage statistics.
     * GET /api/ai/usage/me
     */
    @GetMapping("/usage/me")
    public ResponseEntity<?> getUserUsage(Authentication authentication) {
        try {
            String userId = getUserId(authentication);
            Map<String, Object> usage = aiNoteService.getUserUsage(userId);
            return ResponseEntity.ok(usage);
        } catch (Exception e) {
            log.error("Error getting usage stats: {}", e.getMessage(), e);
            return buildErrorResponse("Failed to get usage stats: " + e.getMessage());
        }
    }

    /**
     * Update user's AI opt-in status.
     * POST /api/ai/settings/opt-in
     */
    @PostMapping("/settings/opt-in")
    public ResponseEntity<?> updateOptIn(
            @RequestBody Map<String, Boolean> settings,
            Authentication authentication) {

        try {
            String userId = getUserId(authentication);
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (settings.containsKey("aiOptIn")) {
                user.setAiOptIn(settings.get("aiOptIn"));
            }
            if (settings.containsKey("aiPiiConsent")) {
                user.setAiPiiConsent(settings.get("aiPiiConsent"));
            }

            userRepository.save(user);

            Map<String, Object> response = new HashMap<>();
            response.put("ok", true);
            response.put("aiOptIn", user.getAiOptIn() != null ? user.getAiOptIn() : false);
            response.put("aiPiiConsent", user.getAiPiiConsent() != null ? user.getAiPiiConsent() : false);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error updating AI settings: {}", e.getMessage(), e);
            return buildErrorResponse("Failed to update settings: " + e.getMessage());
        }
    }

    /**
     * Get user's current AI settings.
     * GET /api/ai/settings
     */
    @GetMapping("/settings")
    public ResponseEntity<?> getSettings(Authentication authentication) {
        try {
            String userId = getUserId(authentication);

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Map<String, Object> settings = new HashMap<>();
            settings.put("aiOptIn", user.getAiOptIn() != null ? user.getAiOptIn() : false);
            settings.put("aiPiiConsent", user.getAiPiiConsent() != null ? user.getAiPiiConsent() : false);

            return ResponseEntity.ok(settings);

        } catch (Exception e) {
            log.error("Error getting AI settings: {}", e.getMessage(), e);
            return buildErrorResponse("Failed to get settings: " + e.getMessage());
        }
    }

    /**
     * Resolve User ID from Authentication principal (Username).
     */
    private String getUserId(Authentication authentication) {
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User not found: " + username))
                .getId();
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("ok", false);
        error.put("error", message);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}

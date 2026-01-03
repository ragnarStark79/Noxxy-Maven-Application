package com.example.noxxy.ai;

import com.example.noxxy.ai.dto.GeminiResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * Low-level HTTP client for Gemini REST API.
 * Handles authentication, retries, and response parsing.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class GeminiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.gemini.api-key}")
    private String apiKey;

    @Value("${ai.gemini.api-url}")
    private String apiUrl;

    @Value("${ai.gemini.model}")
    private String model;

    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF_MS = 1000;

    /**
     * Send a prompt to Gemini API and get structured response.
     * Implements retry logic with exponential backoff for 429 and 5xx errors.
     *
     * @param prompt The prompt to send to Gemini
     * @return GeminiResponse containing parsed result and metadata
     */
    public GeminiResponse sendPrompt(String prompt) {
        long startTime = System.currentTimeMillis();

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                String response = callGeminiApi(prompt);
                long latency = System.currentTimeMillis() - startTime;

                return parseGeminiResponse(response, latency);

            } catch (HttpClientErrorException.TooManyRequests e) {
                log.warn("Rate limited by Gemini API (attempt {}/{})", attempt, MAX_RETRIES);
                if (attempt < MAX_RETRIES) {
                    waitWithExponentialBackoff(attempt);
                } else {
                    return buildErrorResponse("Rate limit exceeded. Please try again later.", startTime);
                }

            } catch (HttpServerErrorException e) {
                log.error("Gemini API server error (attempt {}/{}): {}", attempt, MAX_RETRIES, e.getMessage());
                if (attempt < MAX_RETRIES) {
                    waitWithExponentialBackoff(attempt);
                } else {
                    return buildErrorResponse("Gemini API temporarily unavailable.", startTime);
                }

            } catch (Exception e) {
                log.error("Unexpected error calling Gemini API: {}", e.getMessage(), e);
                return buildErrorResponse("Failed to call AI service: " + e.getMessage(), startTime);
            }
        }

        return buildErrorResponse("Maximum retries exceeded.", startTime);
    }

    /**
     * Make the actual HTTP call to Gemini API.
     */
    private String callGeminiApi(String prompt) {
        // Build the Gemini API endpoint
        String endpoint = String.format("%s/models/%s:generateContent?key=%s",
                apiUrl, model, apiKey);

        // Build request body
        Map<String, Object> requestBody = new HashMap<>();
        Map<String, Object> contentPart = new HashMap<>();
        contentPart.put("text", prompt);

        Map<String, Object> content = new HashMap<>();
        content.put("parts", java.util.List.of(contentPart));

        requestBody.put("contents", java.util.List.of(content));

        // Configure generation settings for JSON responses
        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("temperature", 0.2);
        generationConfig.put("topK", 40);
        generationConfig.put("topP", 0.95);
        generationConfig.put("maxOutputTokens", 1024);
        requestBody.put("generationConfig", generationConfig);

        // Set headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        log.debug("Calling Gemini API with model: {}", model);

        // Make the request
        ResponseEntity<String> response = restTemplate.postForEntity(endpoint, entity, String.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Gemini API returned status: " + response.getStatusCode());
        }

        return response.getBody();
    }

    /**
     * Parse Gemini API response and extract content.
     */
    private GeminiResponse parseGeminiResponse(String rawResponse, long latencyMs) {
        try {
            JsonNode root = objectMapper.readTree(rawResponse);

            // Extract text content from Gemini response structure
            JsonNode candidates = root.path("candidates");
            if (candidates.isEmpty()) {
                throw new RuntimeException("No candidates in Gemini response");
            }

            JsonNode firstCandidate = candidates.get(0);
            JsonNode content = firstCandidate.path("content");
            JsonNode parts = content.path("parts");

            if (parts.isEmpty()) {
                throw new RuntimeException("No parts in Gemini response");
            }

            String textContent = parts.get(0).path("text").asText();

            // Try to parse as JSON (our prompts request JSON responses)
            Map<String, Object> parsedContent;
            try {
                parsedContent = objectMapper.readValue(textContent, Map.class);
            } catch (Exception e) {
                // If not valid JSON, wrap in a generic response
                log.warn("Gemini returned non-JSON response, wrapping: {}",
                        textContent.substring(0, Math.min(100, textContent.length())));
                parsedContent = new HashMap<>();
                parsedContent.put("text", textContent);
            }

            // Extract token usage if available
            Integer tokensUsed = extractTokenCount(root);

            return GeminiResponse.builder()
                    .content(parsedContent)
                    .tokensUsed(tokensUsed)
                    .model(model)
                    .latencyMs(latencyMs)
                    .rawResponse(rawResponse)
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", e.getMessage());
            return buildErrorResponse("Failed to parse AI response: " + e.getMessage(),
                    System.currentTimeMillis() - latencyMs);
        }
    }

    /**
     * Extract token count from Gemini response metadata.
     */
    private Integer extractTokenCount(JsonNode root) {
        try {
            JsonNode usageMetadata = root.path("usageMetadata");
            if (!usageMetadata.isMissingNode()) {
                return usageMetadata.path("totalTokenCount").asInt(0);
            }
        } catch (Exception e) {
            log.debug("Could not extract token count: {}", e.getMessage());
        }
        return 0;
    }

    /**
     * Build an error response.
     */
    private GeminiResponse buildErrorResponse(String error, long startTime) {
        return GeminiResponse.builder()
                .error(error)
                .success(false)
                .latencyMs(System.currentTimeMillis() - startTime)
                .model(model)
                .tokensUsed(0)
                .build();
    }

    /**
     * Wait with exponential backoff between retries.
     */
    private void waitWithExponentialBackoff(int attempt) {
        long waitTime = INITIAL_BACKOFF_MS * (long) Math.pow(2, attempt - 1);
        try {
            Thread.sleep(waitTime);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

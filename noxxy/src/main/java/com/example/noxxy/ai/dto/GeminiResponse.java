package com.example.noxxy.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

/**
 * Internal DTO for Gemini API responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeminiResponse {

    /**
     * Parsed content from Gemini response
     */
    private Map<String, Object> content;

    /**
     * Number of tokens used in this request
     */
    private Integer tokensUsed;

    /**
     * Model that generated the response
     */
    private String model;

    /**
     * Latency in milliseconds
     */
    private Long latencyMs;

    /**
     * Raw response from Gemini API (for debugging)
     */
    private String rawResponse;

    /**
     * Error message if request failed
     */
    private String error;

    /**
     * Whether this was a successful response
     */
    private boolean success;
}

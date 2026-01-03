package com.example.noxxy.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Map;

/**
 * Response DTO for AI operations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiResponse {

    /**
     * Operation success status
     */
    private boolean ok;

    /**
     * Feature that was executed
     */
    private String feature;

    /**
     * AI-generated result (structure varies by feature)
     */
    private Map<String, Object> result;

    /**
     * Metadata about the AI operation
     */
    private AiMetadata meta;

    /**
     * Error message if operation failed
     */
    private String error;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AiMetadata {
        /**
         * AI model used
         */
        private String model;

        /**
         * Tokens consumed
         */
        private Integer tokensUsed;

        /**
         * Source of response: "gemini" or "fallback"
         */
        private String source;

        /**
         * Latency in milliseconds
         */
        private Long latencyMs;

        /**
         * Whether response was served from cache
         */
        private Boolean cached;
    }
}

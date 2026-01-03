package com.example.noxxy.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for AI operations on notes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiRequest {

    /**
     * AI feature to execute.
     * Valid values: summarize, bullets, eli5, grammar, translate, title
     */
    private String feature;

    /**
     * Target language for translation (ISO 639-1 code).
     * Required for 'translate' feature, ignored for others.
     */
    private String targetLang;

    /**
     * Optional parameters for specific features.
     */
    private java.util.Map<String, Object> options;
}

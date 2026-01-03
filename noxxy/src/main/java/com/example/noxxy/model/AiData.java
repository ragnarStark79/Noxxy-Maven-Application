package com.example.noxxy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Nested data structure for storing AI-generated results within a Note.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiData {

    private String summary;
    private List<String> bullets;
    private String eli5;

    // Grammar fix result
    private GrammarResult grammarFix;

    // Map of language code (e.g., "es") to translated text
    private Map<String, String> translations;

    // Suggested titles
    private List<String> autoTitles;

    private LocalDateTime lastUpdated;

    // True if note content has changed since AI generation
    private boolean stale;

    // List of appended AI content blocks
    private List<AiBlock> appendedBlocks;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GrammarResult {
        private String corrected;
        private List<String> changes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AiBlock {
        private String id; // unique ID for the block
        private String feature; // summary, bullets, etc.
        private String content; // The text content
        private String html; // Optional: if we want to store pre-rendered HTML (or reconstructing it on
                             // frontend)
        private String appendedAt;
    }
}

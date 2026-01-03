package com.example.noxxy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity for tracking AI usage per user for quota enforcement.
 */
@Document(collection = "ai_usage")
@CompoundIndex(def = "{'userId': 1, 'date': 1}", unique = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiUsage {

    @Id
    private String id;

    /**
     * User ID who made the AI requests
     */
    private String userId;

    /**
     * Date for this usage record (one record per user per day)
     */
    private LocalDate date;

    /**
     * Total number of AI calls made on this date
     */
    private Integer callCount;

    /**
     * Total tokens consumed on this date
     */
    private Integer tokensUsed;

    /**
     * Timestamp when this record was created
     */
    private LocalDateTime createdAt;

    /**
     * Timestamp when this record was last updated
     */
    private LocalDateTime updatedAt;

    /**
     * Increment usage counters
     */
    public void incrementUsage(int tokens) {
        this.callCount = (this.callCount != null ? this.callCount : 0) + 1;
        this.tokensUsed = (this.tokensUsed != null ? this.tokensUsed : 0) + tokens;
        this.updatedAt = LocalDateTime.now();
    }
}

package com.example.noxxy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for note data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoteResponse {

    private String id;
    private String userId;
    private String title;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String folderId;
    private Boolean isFavorite;
    private Boolean isArchived;
    private LocalDateTime deletedAt;
    private LocalDateTime reminderAt;
    private com.example.noxxy.model.AiData aiData;
    private Boolean aiPanelOpen;
}

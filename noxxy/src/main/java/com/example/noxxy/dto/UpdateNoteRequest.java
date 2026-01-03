package com.example.noxxy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Request DTO for updating an existing note.
 * All fields are optional - only provided fields will be updated.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateNoteRequest {

    private String title;

    private String content;

    private String folderId;

    private LocalDateTime reminderAt;

    private Boolean aiPanelOpen;

    private com.example.noxxy.model.AiData aiData;
}

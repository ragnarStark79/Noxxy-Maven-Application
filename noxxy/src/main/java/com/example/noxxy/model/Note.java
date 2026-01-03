package com.example.noxxy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Note entity representing a user's note with support for:
 * - Folders for organization
 * - Favorites for quick access
 * - Archive for decluttering active notes
 * - Soft delete (trash) with 30-day retention
 * - Reminders for time-based notifications
 */
@Document(collection = "notes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndexes({
        @CompoundIndex(name = "user_deleted_idx", def = "{'userId': 1, 'deletedAt': 1}"),
        @CompoundIndex(name = "user_folder_idx", def = "{'userId': 1, 'folderId': 1}"),
        @CompoundIndex(name = "user_favorite_idx", def = "{'userId': 1, 'isFavorite': 1}"),
        @CompoundIndex(name = "user_archived_idx", def = "{'userId': 1, 'isArchived': 1}")
})
public class Note {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String title;

    private String content;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private String folderId; // Optional - note can be in a folder or at root level

    private Boolean isFavorite;

    private Boolean isArchived;

    /**
     * Soft delete timestamp. When not null, note is in trash.
     * Notes in trash for 30+ days are permanently deleted by scheduled job.
     */
    private LocalDateTime deletedAt;

    /**
     * Optional reminder timestamp in ISO-8601 format.
     * Can be used to trigger notifications.
     */
    @Indexed
    private LocalDateTime reminderAt;

    /**
     * AI-generated content and metadata.
     */
    private AiData aiData;

    /**
     * UI state: whether the AI panel is open for this note.
     */
    @Builder.Default
    private Boolean aiPanelOpen = false;
}

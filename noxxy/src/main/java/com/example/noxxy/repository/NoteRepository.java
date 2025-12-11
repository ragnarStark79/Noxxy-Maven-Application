package com.example.noxxy.repository;

import com.example.noxxy.model.Note;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Note entity.
 * Provides custom query methods for filtering notes by various criteria.
 */
@Repository
public interface NoteRepository extends MongoRepository<Note, String> {

    /**
     * Find all active (non-deleted) notes for a user.
     */
    List<Note> findByUserIdAndDeletedAtIsNull(String userId);

    /**
     * Find all active notes for a user with pagination.
     */
    Page<Note> findByUserIdAndDeletedAtIsNull(String userId, Pageable pageable);

    /**
     * Find active notes in a specific folder.
     */
    List<Note> findByUserIdAndFolderIdAndDeletedAtIsNull(String userId, String folderId);

    /**
     * Find all favorite notes for a user (excluding deleted).
     */
    List<Note> findByUserIdAndIsFavoriteTrueAndDeletedAtIsNull(String userId);

    /**
     * Find all archived notes for a user (excluding deleted).
     */
    List<Note> findByUserIdAndIsArchivedTrueAndDeletedAtIsNull(String userId);

    /**
     * Find all trashed notes for a user.
     */
    List<Note> findByUserIdAndDeletedAtIsNotNull(String userId);

    /**
     * Find note by ID and user ID (for authorization check).
     */
    Optional<Note> findByIdAndUserId(String id, String userId);

    /**
     * Find notes deleted before a specific timestamp (for cleanup job).
     */
    List<Note> findByDeletedAtBefore(LocalDateTime threshold);

    /**
     * Find notes with reminders in a specific time range.
     */
    List<Note> findByUserIdAndReminderAtBetweenAndDeletedAtIsNull(
            String userId,
            LocalDateTime start,
            LocalDateTime end);

    /**
     * Find all notes in a folder (used when deleting folder).
     */
    List<Note> findByFolderId(String folderId);
}

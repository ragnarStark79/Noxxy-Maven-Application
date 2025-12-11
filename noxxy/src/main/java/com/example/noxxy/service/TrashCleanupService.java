package com.example.noxxy.service;

import com.example.noxxy.model.Note;
import com.example.noxxy.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for cleaning up old trashed notes.
 * Implements a scheduled job that runs daily and permanently deletes notes
 * that have been in trash for more than 30 days.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TrashCleanupService {

    private final NoteRepository noteRepository;

    /**
     * Cleanup retention period in days.
     */
    private static final int RETENTION_DAYS = 30;

    /**
     * Scheduled job that runs daily at 2 AM.
     * Permanently deletes notes that have been in trash for 30+ days.
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupOldTrashedNotes() {
        log.info("Starting scheduled trash cleanup job");

        int deletedCount = performCleanup();

        log.info("Scheduled trash cleanup completed. Deleted {} notes", deletedCount);
    }

    /**
     * Manual cleanup method that can be triggered via API endpoint.
     * 
     * @return Number of notes permanently deleted
     */
    public int manualCleanup() {
        log.info("Starting manual trash cleanup");

        int deletedCount = performCleanup();

        log.info("Manual trash cleanup completed. Deleted {} notes", deletedCount);

        return deletedCount;
    }

    /**
     * Perform the actual cleanup logic.
     * Finds and permanently deletes notes older than 30 days in trash.
     * 
     * @return Number of notes deleted
     */
    private int performCleanup() {
        // Calculate threshold date (30 days ago)
        LocalDateTime threshold = LocalDateTime.now().minusDays(RETENTION_DAYS);

        // Find all notes deleted before threshold
        List<Note> oldTrashedNotes = noteRepository.findByDeletedAtBefore(threshold);

        if (oldTrashedNotes.isEmpty()) {
            log.debug("No old trashed notes found for cleanup");
            return 0;
        }

        log.info("Found {} notes to permanently delete (deleted before {})",
                oldTrashedNotes.size(), threshold);

        // Permanently delete each note
        noteRepository.deleteAll(oldTrashedNotes);

        return oldTrashedNotes.size();
    }
}

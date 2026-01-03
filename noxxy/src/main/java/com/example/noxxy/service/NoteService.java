package com.example.noxxy.service;

import com.example.noxxy.dto.CreateNoteRequest;
import com.example.noxxy.dto.NoteResponse;
import com.example.noxxy.dto.UpdateNoteRequest;
import com.example.noxxy.model.Note;
import com.example.noxxy.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for note-related operations including CRUD, favorites, archive,
 * trash, and reminders.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NoteService {

    private final NoteRepository noteRepository;

    /**
     * Create a new note for a user.
     */
    public NoteResponse createNote(String userId, CreateNoteRequest request) {
        log.info("Creating note for user: {}", userId);

        Note note = Note.builder()
                .userId(userId)
                .title(request.getTitle())
                .content(request.getContent())
                .folderId(request.getFolderId())
                .reminderAt(request.getReminderAt())
                .isFavorite(false)
                .isArchived(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Note savedNote = noteRepository.save(note);
        return toResponse(savedNote);
    }

    /**
     * Get all notes for a user with optional filters.
     * 
     * @param userId       User ID
     * @param folderId     Optional folder filter
     * @param favorites    Optional favorites filter
     * @param archived     Optional archived filter
     * @param includeTrash Whether to include trashed notes
     */
    public List<NoteResponse> getUserNotes(
            String userId,
            String folderId,
            Boolean favorites,
            Boolean archived,
            Boolean includeTrash) {
        List<Note> notes;

        // Filter by trash status
        if (includeTrash != null && includeTrash) {
            notes = noteRepository.findByUserIdAndDeletedAtIsNotNull(userId);
        } else {
            // Get active notes
            notes = noteRepository.findByUserIdAndDeletedAtIsNull(userId);

            // Apply additional filters
            if (folderId != null) {
                String finalFolderId = folderId;
                notes = notes.stream()
                        .filter(n -> finalFolderId.equals(n.getFolderId()))
                        .collect(Collectors.toList());
            }

            if (favorites != null && favorites) {
                notes = notes.stream()
                        .filter(Note::getIsFavorite)
                        .collect(Collectors.toList());
            }

            if (archived != null && archived) {
                notes = notes.stream()
                        .filter(Note::getIsArchived)
                        .collect(Collectors.toList());
            }
        }

        return notes.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get a single note by ID (with authorization check).
     */
    public NoteResponse getNoteById(String userId, String noteId) {
        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        return toResponse(note);
    }

    /**
     * Update a note.
     */
    public NoteResponse updateNote(String userId, String noteId, UpdateNoteRequest request) {
        log.info("Updating note {} for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        // Update only provided fields
        if (request.getTitle() != null) {
            note.setTitle(request.getTitle());
        }
        // Check if content changed
        if (request.getContent() != null && !request.getContent().equals(note.getContent())) {
            note.setContent(request.getContent());
            if (note.getAiData() != null) {
                note.getAiData().setStale(true);
            }
        } else if (request.getContent() != null) {
            note.setContent(request.getContent());
        }
        if (request.getFolderId() != null) {
            note.setFolderId(request.getFolderId());
        }
        if (request.getReminderAt() != null) {
            note.setReminderAt(request.getReminderAt());
        }
        if (request.getAiPanelOpen() != null) {
            note.setAiPanelOpen(request.getAiPanelOpen());
        }
        if (request.getAiData() != null) {
            note.setAiData(request.getAiData());
        }

        note.setUpdatedAt(LocalDateTime.now());

        Note updatedNote = noteRepository.save(note);
        return toResponse(updatedNote);
    }

    /**
     * Move note to trash (soft delete).
     */
    public NoteResponse moveToTrash(String userId, String noteId) {
        log.info("Moving note {} to trash for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        note.setDeletedAt(LocalDateTime.now());
        Note trashedNote = noteRepository.save(note);

        return toResponse(trashedNote);
    }

    /**
     * Restore note from trash.
     */
    public NoteResponse restoreFromTrash(String userId, String noteId) {
        log.info("Restoring note {} from trash for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        if (note.getDeletedAt() == null) {
            throw new IllegalStateException("Note is not in trash");
        }

        note.setDeletedAt(null);
        Note restoredNote = noteRepository.save(note);

        return toResponse(restoredNote);
    }

    /**
     * Permanently delete a note (only allowed if already in trash).
     */
    public void permanentlyDelete(String userId, String noteId) {
        log.info("Permanently deleting note {} for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        if (note.getDeletedAt() == null) {
            throw new IllegalStateException("Note must be in trash before permanent deletion");
        }

        noteRepository.delete(note);
    }

    /**
     * Toggle favorite status of a note.
     */
    public NoteResponse toggleFavorite(String userId, String noteId) {
        log.info("Toggling favorite for note {} for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        note.setIsFavorite(!note.getIsFavorite());
        note.setUpdatedAt(LocalDateTime.now());

        Note updatedNote = noteRepository.save(note);
        return toResponse(updatedNote);
    }

    /**
     * Toggle archive status of a note.
     */
    public NoteResponse toggleArchive(String userId, String noteId) {
        log.info("Toggling archive for note {} for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        note.setIsArchived(!note.getIsArchived());
        note.setUpdatedAt(LocalDateTime.now());

        Note updatedNote = noteRepository.save(note);
        return toResponse(updatedNote);
    }

    /**
     * Set or update reminder for a note.
     */
    public NoteResponse setReminder(String userId, String noteId, LocalDateTime reminderAt) {
        log.info("Setting reminder for note {} for user: {}", noteId, userId);

        Note note = noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found or unauthorized"));

        note.setReminderAt(reminderAt);
        note.setUpdatedAt(LocalDateTime.now());

        Note updatedNote = noteRepository.save(note);
        return toResponse(updatedNote);
    }

    /**
     * Get upcoming reminders for the next 24 hours.
     */
    public List<NoteResponse> getUpcomingReminders(String userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.plusHours(24);

        List<Note> notes = noteRepository.findByUserIdAndReminderAtBetweenAndDeletedAtIsNull(
                userId, now, tomorrow);

        return notes.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Convert Note entity to NoteResponse DTO.
     */
    private NoteResponse toResponse(Note note) {
        return NoteResponse.builder()
                .id(note.getId())
                .userId(note.getUserId())
                .title(note.getTitle())
                .content(note.getContent())
                .createdAt(note.getCreatedAt())
                .updatedAt(note.getUpdatedAt())
                .folderId(note.getFolderId())
                .isFavorite(note.getIsFavorite())
                .isArchived(note.getIsArchived())
                .deletedAt(note.getDeletedAt())
                .reminderAt(note.getReminderAt())
                .aiData(note.getAiData())
                .aiPanelOpen(note.getAiPanelOpen())
                .build();
    }
}

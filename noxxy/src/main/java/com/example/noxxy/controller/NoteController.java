package com.example.noxxy.controller;

import com.example.noxxy.dto.CreateNoteRequest;
import com.example.noxxy.dto.NoteResponse;
import com.example.noxxy.dto.UpdateNoteRequest;
import com.example.noxxy.model.User;
import com.example.noxxy.repository.UserRepository;
import com.example.noxxy.service.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST controller for note-related endpoints.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
@Tag(name = "Notes", description = "Note management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class NoteController {

    private final NoteService noteService;
    private final UserRepository userRepository;

    /**
     * Create a new note.
     */
    @PostMapping
    @Operation(summary = "Create a new note")
    public ResponseEntity<NoteResponse> createNote(
            @Valid @RequestBody CreateNoteRequest request,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse response = noteService.createNote(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get all notes with optional filters.
     */
    @GetMapping
    @Operation(summary = "List user notes with optional filters")
    public ResponseEntity<List<NoteResponse>> getNotes(
            @Parameter(description = "Filter by folder ID") @RequestParam(required = false) String folderId,

            @Parameter(description = "Filter favorites only") @RequestParam(required = false) Boolean favorites,

            @Parameter(description = "Filter archived only") @RequestParam(required = false) Boolean archived,

            @Parameter(description = "Include trashed notes") @RequestParam(required = false, defaultValue = "false") Boolean includeTrash,

            Authentication authentication) {
        String userId = getUserId(authentication);
        List<NoteResponse> notes = noteService.getUserNotes(
                userId, folderId, favorites, archived, includeTrash);
        return ResponseEntity.ok(notes);
    }

    /**
     * Get a single note by ID.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get a note by ID")
    public ResponseEntity<NoteResponse> getNote(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.getNoteById(userId, id);
        return ResponseEntity.ok(note);
    }

    /**
     * Update a note.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update a note")
    public ResponseEntity<NoteResponse> updateNote(
            @PathVariable String id,
            @Valid @RequestBody UpdateNoteRequest request,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.updateNote(userId, id, request);
        return ResponseEntity.ok(note);
    }

    /**
     * Move note to trash (soft delete).
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Move note to trash (soft delete)")
    public ResponseEntity<NoteResponse> moveToTrash(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.moveToTrash(userId, id);
        return ResponseEntity.ok(note);
    }

    /**
     * Restore note from trash.
     */
    @PostMapping("/{id}/restore")
    @Operation(summary = "Restore note from trash")
    public ResponseEntity<NoteResponse> restoreFromTrash(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.restoreFromTrash(userId, id);
        return ResponseEntity.ok(note);
    }

    /**
     * Permanently delete a note (only if in trash).
     */
    @DeleteMapping("/{id}/permanent")
    @Operation(summary = "Permanently delete a note (only if in trash)")
    public ResponseEntity<Void> permanentlyDelete(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        noteService.permanentlyDelete(userId, id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Toggle favorite status.
     */
    @PostMapping("/{id}/favorite")
    @Operation(summary = "Toggle favorite status")
    public ResponseEntity<NoteResponse> toggleFavorite(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.toggleFavorite(userId, id);
        return ResponseEntity.ok(note);
    }

    /**
     * Toggle archive status.
     */
    @PostMapping("/{id}/archive")
    @Operation(summary = "Toggle archive status")
    public ResponseEntity<NoteResponse> toggleArchive(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.toggleArchive(userId, id);
        return ResponseEntity.ok(note);
    }

    /**
     * Set or update reminder.
     */
    @PostMapping("/{id}/reminder")
    @Operation(summary = "Set or update reminder for a note")
    public ResponseEntity<NoteResponse> setReminder(
            @PathVariable String id,
            @Parameter(description = "Reminder timestamp in ISO-8601 format") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime reminderAt,
            Authentication authentication) {
        String userId = getUserId(authentication);
        NoteResponse note = noteService.setReminder(userId, id, reminderAt);
        return ResponseEntity.ok(note);
    }

    /**
     * Get upcoming reminders for the next 24 hours.
     */
    @GetMapping("/reminders/upcoming")
    @Operation(summary = "Get upcoming reminders for next 24 hours")
    public ResponseEntity<List<NoteResponse>> getUpcomingReminders(Authentication authentication) {
        String userId = getUserId(authentication);
        List<NoteResponse> notes = noteService.getUpcomingReminders(userId);
        return ResponseEntity.ok(notes);
    }

    /**
     * Helper method to get user ID from authentication.
     */
    private String getUserId(Authentication authentication) {
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User not found"))
                .getId();
    }
}

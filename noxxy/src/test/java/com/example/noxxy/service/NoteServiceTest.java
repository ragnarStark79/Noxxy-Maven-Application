package com.example.noxxy.service;

import com.example.noxxy.dto.CreateNoteRequest;
import com.example.noxxy.dto.NoteResponse;
import com.example.noxxy.dto.UpdateNoteRequest;
import com.example.noxxy.model.Note;
import com.example.noxxy.repository.NoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for NoteService.
 */
@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    private NoteRepository noteRepository;

    @InjectMocks
    private NoteService noteService;

    private String userId;
    private Note note;

    @BeforeEach
    void setUp() {
        userId = "user123";

        note = Note.builder()
                .id("note123")
                .userId(userId)
                .title("Test Note")
                .content("Test content")
                .isFavorite(false)
                .isArchived(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void testCreateNote() {
        // Arrange
        CreateNoteRequest request = CreateNoteRequest.builder()
                .title("New Note")
                .content("New content")
                .build();

        when(noteRepository.save(any(Note.class))).thenReturn(note);

        // Act
        NoteResponse response = noteService.createNote(userId, request);

        // Assert
        assertNotNull(response);
        assertEquals("note123", response.getId());
        assertEquals("Test Note", response.getTitle());

        verify(noteRepository).save(any(Note.class));
    }

    @Test
    void testGetNoteById() {
        // Arrange
        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));

        // Act
        NoteResponse response = noteService.getNoteById(userId, "note123");

        // Assert
        assertNotNull(response);
        assertEquals("note123", response.getId());
        assertEquals("Test Note", response.getTitle());

        verify(noteRepository).findByIdAndUserId("note123", userId);
    }

    @Test
    void testGetNoteByIdNotFound() {
        // Arrange
        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> noteService.getNoteById(userId, "note123"));

        verify(noteRepository).findByIdAndUserId("note123", userId);
    }

    @Test
    void testUpdateNote() {
        // Arrange
        UpdateNoteRequest request = UpdateNoteRequest.builder()
                .title("Updated Title")
                .content("Updated content")
                .build();

        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));
        when(noteRepository.save(any(Note.class))).thenReturn(note);

        // Act
        NoteResponse response = noteService.updateNote(userId, "note123", request);

        // Assert
        assertNotNull(response);
        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository).save(any(Note.class));
    }

    @Test
    void testMoveToTrash() {
        // Arrange
        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));
        when(noteRepository.save(any(Note.class))).thenReturn(note);

        // Act
        NoteResponse response = noteService.moveToTrash(userId, "note123");

        // Assert
        assertNotNull(response);
        assertNotNull(note.getDeletedAt());

        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository).save(note);
    }

    @Test
    void testRestoreFromTrash() {
        // Arrange
        note.setDeletedAt(LocalDateTime.now());

        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));
        when(noteRepository.save(any(Note.class))).thenReturn(note);

        // Act
        NoteResponse response = noteService.restoreFromTrash(userId, "note123");

        // Assert
        assertNotNull(response);
        assertNull(note.getDeletedAt());

        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository).save(note);
    }

    @Test
    void testRestoreFromTrashNotInTrash() {
        // Arrange
        note.setDeletedAt(null);

        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));

        // Act & Assert
        assertThrows(IllegalStateException.class,
                () -> noteService.restoreFromTrash(userId, "note123"));

        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository, never()).save(any());
    }

    @Test
    void testPermanentlyDelete() {
        // Arrange
        note.setDeletedAt(LocalDateTime.now());

        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));

        // Act
        noteService.permanentlyDelete(userId, "note123");

        // Assert
        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository).delete(note);
    }

    @Test
    void testPermanentlyDeleteNotInTrash() {
        // Arrange
        note.setDeletedAt(null);

        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));

        // Act & Assert
        assertThrows(IllegalStateException.class,
                () -> noteService.permanentlyDelete(userId, "note123"));

        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository, never()).delete(any());
    }

    @Test
    void testToggleFavorite() {
        // Arrange
        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));
        when(noteRepository.save(any(Note.class))).thenReturn(note);

        // Act
        NoteResponse response = noteService.toggleFavorite(userId, "note123");

        // Assert
        assertNotNull(response);
        assertTrue(note.getIsFavorite());

        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository).save(note);
    }

    @Test
    void testToggleArchive() {
        // Arrange
        when(noteRepository.findByIdAndUserId(anyString(), anyString()))
                .thenReturn(Optional.of(note));
        when(noteRepository.save(any(Note.class))).thenReturn(note);

        // Act
        NoteResponse response = noteService.toggleArchive(userId, "note123");

        // Assert
        assertNotNull(response);
        assertTrue(note.getIsArchived());

        verify(noteRepository).findByIdAndUserId("note123", userId);
        verify(noteRepository).save(note);
    }
}

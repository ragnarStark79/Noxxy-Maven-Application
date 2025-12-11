package com.example.noxxy.controller;

import com.example.noxxy.dto.*;
import com.example.noxxy.model.User;
import com.example.noxxy.repository.NoteRepository;
import com.example.noxxy.repository.UserRepository;
import com.example.noxxy.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for note CRUD operations.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoteControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    private String authToken;
    private User testUser;

    @BeforeEach
    void setUp() {
        // Clean up database
        noteRepository.deleteAll();
        userRepository.deleteAll();

        // Create test user
        testUser = User.builder()
                .username("testuser")
                .email("test@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .createdAt(LocalDateTime.now())
                .build();
        testUser = userRepository.save(testUser);

        // Generate JWT token
        authToken = jwtUtil.generateToken(testUser.getUsername());
    }

    @Test
    void testCreateAndRetrieveNote() throws Exception {
        // Create a note
        CreateNoteRequest createRequest = CreateNoteRequest.builder()
                .title("Test Note")
                .content("Test content")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Test Note"))
                .andExpect(jsonPath("$.content").value("Test content"))
                .andExpect(jsonPath("$.isFavorite").value(false))
                .andExpect(jsonPath("$.isArchived").value(false))
                .andReturn();

        String createResponseBody = createResult.getResponse().getContentAsString();
        NoteResponse createdNote = objectMapper.readValue(createResponseBody, NoteResponse.class);

        // Retrieve the note
        mockMvc.perform(get("/api/notes/" + createdNote.getId())
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdNote.getId()))
                .andExpect(jsonPath("$.title").value("Test Note"));
    }

    @Test
    void testUpdateNote() throws Exception {
        // Create a note
        CreateNoteRequest createRequest = CreateNoteRequest.builder()
                .title("Original Title")
                .content("Original content")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        NoteResponse createdNote = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                NoteResponse.class);

        // Update the note
        UpdateNoteRequest updateRequest = UpdateNoteRequest.builder()
                .title("Updated Title")
                .content("Updated content")
                .build();

        mockMvc.perform(put("/api/notes/" + createdNote.getId())
                .header("Authorization", "Bearer " + authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.content").value("Updated content"));
    }

    @Test
    void testSoftDeleteAndRestore() throws Exception {
        // Create a note
        CreateNoteRequest createRequest = CreateNoteRequest.builder()
                .title("Note to Delete")
                .content("Content")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        NoteResponse createdNote = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                NoteResponse.class);

        // Move to trash (soft delete)
        mockMvc.perform(delete("/api/notes/" + createdNote.getId())
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedAt").exists());

        // Verify note is not in regular list
        mockMvc.perform(get("/api/notes")
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        // Verify note is in trash
        mockMvc.perform(get("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .param("includeTrash", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].deletedAt").exists());

        // Restore from trash
        mockMvc.perform(post("/api/notes/" + createdNote.getId() + "/restore")
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedAt").doesNotExist());

        // Verify note is back in regular list
        mockMvc.perform(get("/api/notes")
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void testPermanentDelete() throws Exception {
        // Create a note
        CreateNoteRequest createRequest = CreateNoteRequest.builder()
                .title("Note to Delete Permanently")
                .content("Content")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        NoteResponse createdNote = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                NoteResponse.class);

        // Move to trash first
        mockMvc.perform(delete("/api/notes/" + createdNote.getId())
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk());

        // Permanently delete
        mockMvc.perform(delete("/api/notes/" + createdNote.getId() + "/permanent")
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNoContent());

        // Verify note is completely gone
        mockMvc.perform(get("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .param("includeTrash", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void testToggleFavorite() throws Exception {
        // Create a note
        CreateNoteRequest createRequest = CreateNoteRequest.builder()
                .title("Favorite Test")
                .content("Content")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/notes")
                .header("Authorization", "Bearer " + authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        NoteResponse createdNote = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                NoteResponse.class);

        // Toggle favorite
        mockMvc.perform(post("/api/notes/" + createdNote.getId() + "/favorite")
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFavorite").value(true));

        // Toggle again
        mockMvc.perform(post("/api/notes/" + createdNote.getId() + "/favorite")
                .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFavorite").value(false));
    }

    @Test
    void testUnauthorizedAccess() throws Exception {
        // Try to access without token
        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isForbidden());

        // Try with invalid token
        mockMvc.perform(get("/api/notes")
                .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isForbidden());
    }
}

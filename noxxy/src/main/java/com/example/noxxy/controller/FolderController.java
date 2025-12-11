package com.example.noxxy.controller;

import com.example.noxxy.dto.CreateFolderRequest;
import com.example.noxxy.dto.FolderResponse;
import com.example.noxxy.dto.UpdateFolderRequest;
import com.example.noxxy.model.User;
import com.example.noxxy.repository.UserRepository;
import com.example.noxxy.service.FolderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for folder-related endpoints.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/folders")
@RequiredArgsConstructor
@Tag(name = "Folders", description = "Folder management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class FolderController {

    private final FolderService folderService;
    private final UserRepository userRepository;

    /**
     * Create a new folder.
     */
    @PostMapping
    @Operation(summary = "Create a new folder")
    public ResponseEntity<FolderResponse> createFolder(
            @Valid @RequestBody CreateFolderRequest request,
            Authentication authentication) {
        String userId = getUserId(authentication);
        FolderResponse response = folderService.createFolder(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get all folders for the current user.
     */
    @GetMapping
    @Operation(summary = "List all folders")
    public ResponseEntity<List<FolderResponse>> getFolders(Authentication authentication) {
        String userId = getUserId(authentication);
        List<FolderResponse> folders = folderService.getUserFolders(userId);
        return ResponseEntity.ok(folders);
    }

    /**
     * Update a folder.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update a folder")
    public ResponseEntity<FolderResponse> updateFolder(
            @PathVariable String id,
            @Valid @RequestBody UpdateFolderRequest request,
            Authentication authentication) {
        String userId = getUserId(authentication);
        FolderResponse folder = folderService.updateFolder(userId, id, request);
        return ResponseEntity.ok(folder);
    }

    /**
     * Delete a folder (moves contained notes to root).
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a folder (notes moved to root)")
    public ResponseEntity<Void> deleteFolder(
            @PathVariable String id,
            Authentication authentication) {
        String userId = getUserId(authentication);
        folderService.deleteFolder(userId, id);
        return ResponseEntity.noContent().build();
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

package com.example.noxxy.service;

import com.example.noxxy.dto.CreateFolderRequest;
import com.example.noxxy.dto.FolderResponse;
import com.example.noxxy.dto.UpdateFolderRequest;
import com.example.noxxy.model.Folder;
import com.example.noxxy.model.Note;
import com.example.noxxy.repository.FolderRepository;
import com.example.noxxy.repository.NoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for folder-related operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FolderService {

    private final FolderRepository folderRepository;
    private final NoteRepository noteRepository;

    /**
     * Create a new folder for a user.
     */
    public FolderResponse createFolder(String userId, CreateFolderRequest request) {
        log.info("Creating folder for user: {}", userId);

        Folder folder = Folder.builder()
                .userId(userId)
                .name(request.getName())
                .createdAt(LocalDateTime.now())
                .build();

        Folder savedFolder = folderRepository.save(folder);
        return toResponse(savedFolder);
    }

    /**
     * Get all folders for a user.
     */
    public List<FolderResponse> getUserFolders(String userId) {
        List<Folder> folders = folderRepository.findByUserId(userId);

        return folders.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Update a folder name.
     */
    public FolderResponse updateFolder(String userId, String folderId, UpdateFolderRequest request) {
        log.info("Updating folder {} for user: {}", folderId, userId);

        Folder folder = folderRepository.findByIdAndUserId(folderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found or unauthorized"));

        folder.setName(request.getName());
        Folder updatedFolder = folderRepository.save(folder);

        return toResponse(updatedFolder);
    }

    /**
     * Delete a folder and move all contained notes to root (set folderId to null).
     */
    @Transactional
    public void deleteFolder(String userId, String folderId) {
        log.info("Deleting folder {} for user: {}", folderId, userId);

        Folder folder = folderRepository.findByIdAndUserId(folderId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Folder not found or unauthorized"));

        // Move all notes in this folder to root level
        List<Note> notesInFolder = noteRepository.findByFolderId(folderId);
        for (Note note : notesInFolder) {
            note.setFolderId(null);
            note.setUpdatedAt(LocalDateTime.now());
        }
        noteRepository.saveAll(notesInFolder);

        // Delete the folder
        folderRepository.delete(folder);

        log.info("Deleted folder {} and moved {} notes to root", folderId, notesInFolder.size());
    }

    /**
     * Convert Folder entity to FolderResponse DTO.
     */
    private FolderResponse toResponse(Folder folder) {
        return FolderResponse.builder()
                .id(folder.getId())
                .userId(folder.getUserId())
                .name(folder.getName())
                .createdAt(folder.getCreatedAt())
                .build();
    }
}

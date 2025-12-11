package com.example.noxxy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Folder entity for organizing notes.
 * Each folder belongs to a single user.
 */
@Document(collection = "folders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndex(name = "user_folder_name_idx", def = "{'userId': 1, 'name': 1}")
public class Folder {

    @Id
    private String id;

    private String userId;

    private String name;

    private LocalDateTime createdAt;
}

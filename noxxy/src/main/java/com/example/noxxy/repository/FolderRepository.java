package com.example.noxxy.repository;

import com.example.noxxy.model.Folder;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Folder entity.
 */
@Repository
public interface FolderRepository extends MongoRepository<Folder, String> {

    /**
     * Find all folders for a user.
     */
    List<Folder> findByUserId(String userId);

    /**
     * Find folder by ID and user ID (for authorization check).
     */
    Optional<Folder> findByIdAndUserId(String id, String userId);
}

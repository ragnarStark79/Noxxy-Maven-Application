package com.example.noxxy.repository;

import com.example.noxxy.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for User entity.
 * Provides custom query methods for authentication and user lookup.
 */
@Repository
public interface UserRepository extends MongoRepository<User, String> {

    /**
     * Find user by username (case-sensitive).
     */
    Optional<User> findByUsername(String username);

    /**
     * Find user by email (case-sensitive).
     */
    Optional<User> findByEmail(String email);

    /**
     * Check if username already exists.
     */
    boolean existsByUsername(String username);

    /**
     * Check if email already exists.
     */
    boolean existsByEmail(String email);
}

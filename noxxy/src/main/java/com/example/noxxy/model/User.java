package com.example.noxxy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * User entity representing a registered user in the system.
 * Passwords are stored as BCrypt hashes for security.
 */
@Document(collection = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    private String username;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;

    private LocalDateTime createdAt;

    /**
     * Whether user has opted in to AI features (default: false)
     */
    @Builder.Default
    private Boolean aiOptIn = false;

    /**
     * Whether user consents to sending PII to AI service (default: false)
     */
    @Builder.Default
    private Boolean aiPiiConsent = false;
}

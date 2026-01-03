package com.example.noxxy.repository;

import com.example.noxxy.model.AiUsage;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for AI usage tracking and quota enforcement.
 */
@Repository
public interface AiUsageRepository extends MongoRepository<AiUsage, String> {

    /**
     * Find usage record for a specific user and date.
     */
    Optional<AiUsage> findByUserIdAndDate(String userId, LocalDate date);

    /**
     * Find all usage records for a specific user.
     */
    List<AiUsage> findByUserId(String userId);

    /**
     * Find all usage records for a specific date (admin queries).
     */
    List<AiUsage> findByDate(LocalDate date);

    /**
     * Delete all usage records before a certain date (cleanup).
     */
    void deleteByDateBefore(LocalDate date);
}

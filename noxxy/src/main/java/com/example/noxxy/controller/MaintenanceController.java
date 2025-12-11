package com.example.noxxy.controller;

import com.example.noxxy.service.TrashCleanupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for maintenance operations.
 * All endpoints require authentication.
 */
@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
@Tag(name = "Maintenance", description = "Maintenance and cleanup endpoints")
@SecurityRequirement(name = "bearerAuth")
public class MaintenanceController {

    private final TrashCleanupService trashCleanupService;

    /**
     * Manually trigger trash cleanup.
     * Permanently deletes notes that have been in trash for 30+ days.
     */
    @GetMapping("/trash/cleanup")
    @Operation(summary = "Manually cleanup old trashed notes (30+ days)")
    public ResponseEntity<Map<String, Object>> cleanupTrash() {
        int deletedCount = trashCleanupService.manualCleanup();

        return ResponseEntity.ok(Map.of(
                "message", "Trash cleanup completed",
                "deletedCount", deletedCount));
    }
}

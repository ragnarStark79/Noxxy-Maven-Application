package com.example.noxxy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for Noxxy Notes Management System.
 * 
 * Enables Spring Boot auto-configuration and scheduling for the trash cleanup job.
 */
@SpringBootApplication
@EnableScheduling
public class NoxxyApplication {

    public static void main(String[] args) {
        SpringApplication.run(NoxxyApplication.class, args);
    }
}

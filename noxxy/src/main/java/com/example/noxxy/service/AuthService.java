package com.example.noxxy.service;

import com.example.noxxy.dto.AuthResponse;
import com.example.noxxy.dto.LoginRequest;
import com.example.noxxy.dto.RegisterRequest;
import com.example.noxxy.model.User;
import com.example.noxxy.repository.UserRepository;
import com.example.noxxy.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Service for handling user authentication (register and login).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    /**
     * Register a new user.
     * 
     * @param request Registration request with username, email, and password
     * @return Authentication response with JWT token
     * @throws IllegalArgumentException if username or email already exists
     */
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user: {}", request.getUsername());

        // Check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        // Create new user with hashed password
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .createdAt(LocalDateTime.now())
                .build();

        userRepository.save(user);

        // Generate JWT token
        String token = jwtUtil.generateToken(user.getUsername());

        log.info("User registered successfully: {}", user.getUsername());

        return AuthResponse.of(token);
    }

    /**
     * Authenticate user and generate JWT token.
     * 
     * @param request Login request with username and password
     * @return Authentication response with JWT token
     * @throws org.springframework.security.core.AuthenticationException if
     *                                                                   credentials
     *                                                                   are invalid
     */
    public AuthResponse login(LoginRequest request) {
        log.info("User login attempt: {}", request.getUsername());

        // Authenticate user
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()));

        // Generate JWT token
        String token = jwtUtil.generateToken(request.getUsername());

        log.info("User logged in successfully: {}", request.getUsername());

        return AuthResponse.of(token);
    }
}

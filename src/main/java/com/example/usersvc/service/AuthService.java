package com.example.usersvc.service;

import com.example.usersvc.dto.AuthRequest;
import com.example.usersvc.dto.AuthResponse;
import com.example.usersvc.entity.User;
import com.example.usersvc.repository.UserRepository;
import com.example.usersvc.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.HashSet;
import java.util.Set;

@Service
@Slf4j
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private JwtUtil jwtUtil;

    public String register(AuthRequest request) {
        log.info("Registration attempt for username: {}", request.getUsername());

        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            log.warn("Registration failed: Empty username");
            throw new IllegalArgumentException("Username cannot be empty");
        }

        if (request.getPassword() == null || request.getPassword().length() < 6) {
            log.warn("Registration failed: Password too short");
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            log.warn("Registration failed: Username already taken - {}", request.getUsername());
            throw new IllegalArgumentException("Username already taken");
        }

        User newUser = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .roles(new HashSet<>(Set.of("ROLE_USER")))
                .build();

        userRepository.save(newUser);
        log.info("User registered successfully: {}", request.getUsername());

        return "User registered successfully";
    }

    public AuthResponse login(AuthRequest request) {
        log.info("Login attempt for username: {}", request.getUsername());

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );

            log.info("Authentication successful for user: {}", request.getUsername());

        } catch (BadCredentialsException e) {
            log.error("Login failed: Invalid credentials for user: {}", request.getUsername());
            throw new BadCredentialsException("Invalid username or password");
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());

        String token = jwtUtil.generateToken(userDetails);
        log.info("JWT token generated for user: {}", request.getUsername());

        return AuthResponse.builder()
                .token(token)
                .message("Login successful")
                .userId(userRepository.findByUsername(request.getUsername()).get().getId())
                .build();
    }
}

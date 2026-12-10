package com.example.jwt.controller;



import com.example.jwt.dto.AuthRequest;
import com.example.jwt.dto.RefreshTokenRequest;
import com.example.jwt.dto.RegisterRequest;

import com.example.jwt.dto.TokenResponse;

import com.example.jwt.model.User;

import com.example.jwt.repository.UserRepository;

import com.example.jwt.service.RefreshTokenService;

import com.example.jwt.service.UserService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import io.swagger.v3.oas.annotations.tags.Tag;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;


import java.util.Map;



@Tag(name = "Auth", description = "Authentication endpoints")

@RestController

@RequestMapping("/api/auth")

@RequiredArgsConstructor

public class AuthController {



    private final UserService userService;

    private final UserRepository userRepository;

    private final RefreshTokenService refreshTokenService;

    private final UserDetailsService userDetailsService;

    private final PasswordEncoder passwordEncoder;



    @Operation(summary = "Register new user")

    @SecurityRequirements

    @PostMapping("/register")

    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {

        userService.registerUser(request.getUsername(), request.getPassword(), request.getRole());

        return ResponseEntity.ok(Map.of("message", "Konto zostało utworzone pomyślnie"));

    }



    @Operation(summary = "Login user and get access + refresh tokens")

    @SecurityRequirements

    @PostMapping("/login")

    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request) {

        String username = request.getUsername();

        String password = request.getPassword();



        UserDetails userDetails = userDetailsService.loadUserByUsername(username);



        if (!passwordEncoder.matches(password, userDetails.getPassword())) {

            return ResponseEntity.badRequest().body(Map.of("error", "Bad credentials"));

        }



        User user = userRepository.findByUsername(username).orElseThrow();

        return ResponseEntity.ok(refreshTokenService.createTokenPair(user));

    }



    @Operation(summary = "Refresh access token using refresh token")

    @SecurityRequirements

    @PostMapping("/refresh")

    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {

        return ResponseEntity.ok(refreshTokenService.rotateTokens(request.getRefreshToken()));

    }



    @Operation(summary = "Logout and revoke refresh token")

    @SecurityRequirements

    @PostMapping("/logout")

    public ResponseEntity<?> logout(@RequestBody(required = false) RefreshTokenRequest request) {

        if (request != null && request.getRefreshToken() != null) {

            refreshTokenService.revoke(request.getRefreshToken());

        }

        return ResponseEntity.ok(Map.of("message", "Wylogowano pomyślnie"));

    }



    @Operation(summary = "Get current authenticated user profile")

    @GetMapping("/me")

    public ResponseEntity<?> me(@AuthenticationPrincipal UserDetails userDetails) {

        if (userDetails == null) {

            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        }



        User user = userRepository.findByUsername(userDetails.getUsername())

                .orElseThrow();



        return ResponseEntity.ok(Map.of(

                "id", user.getId(),

                "username", user.getUsername(),

                "role", user.getRole().getAuthority()

        ));

    }

}


package com.example.generator.service;

import com.example.generator.dto.LoginRequest;
import com.example.generator.dto.SignupRequest;
import com.example.generator.dto.TokenResponse;
import com.example.generator.models.User;
import org.springframework.http.ResponseEntity;

public interface AuthService {
    TokenResponse login(LoginRequest request);
    ResponseEntity<?> signup(SignupRequest request);
    ResponseEntity<?> refreshAccessToken(String bearerToken);
}

package com.example.generator.service;

import com.example.generator.dto.LoginRequest;
import com.example.generator.dto.SignupRequest;
import com.example.generator.dto.TokenResponse;
import com.example.generator.enums.Role;
import com.example.generator.models.User;
import com.example.generator.repo.UserRepository;
import com.example.generator.util.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           JwtUtil jwtUtil,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           UserDetailsService userDetailsService) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userDetailsService = userDetailsService;
    }


    @Override
    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());
        String accessToken = jwtUtil.generateToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        int expiresInSeconds = jwtUtil.getAccessTokenValiditySeconds();

        return new TokenResponse(
                accessToken,
                refreshToken,
                "Bearer",
                expiresInSeconds
        );
    }

    @Override
    public ResponseEntity<?> signup(SignupRequest request) {
//        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
//            return ResponseEntity.badRequest().body("Username is already taken");
//        }

        // Check if emailId exists
        if (userRepository.findByEmailId(request.getEmailId()).isPresent()) {
            return ResponseEntity.badRequest().body("Email ID is already registered !!");
        }


        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstname());
        user.setLastName(request.getLastname());
        user.setEmailId(request.getEmailId()); // ← FIXED: Ensure getter is named getEmailId()

        // Assign roles
        Set<Role> roles = new HashSet<>();
        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            for (String role : request.getRoles()) {
                try {
                    roles.add(Role.valueOf(role.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    return ResponseEntity.badRequest().body("Invalid role: " + role);
                }
            }
        } else {
            roles.add(Role.ROLE_USER); // Default role
        }

        user.setRoles(roles);
        userRepository.save(user);

        return ResponseEntity.ok("User registered successfully");
    }


    @Override
    public ResponseEntity<?> refreshAccessToken(String bearerToken) {
        if (bearerToken == null || !bearerToken.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or missing Authorization header");
        }

        String refreshToken = bearerToken.substring(7);

        try {
            String username = jwtUtil.extractUsername(refreshToken);
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            if (!jwtUtil.validateToken(refreshToken, userDetails)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid refresh token");
            }

            String newAccessToken = jwtUtil.generateToken(userDetails);
            return ResponseEntity.ok(new TokenResponse(
                    newAccessToken,
                    refreshToken,
                    "Bearer",
                    jwtUtil.getAccessTokenValiditySeconds()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Refresh failed: " + e.getMessage());
        }
    }

}

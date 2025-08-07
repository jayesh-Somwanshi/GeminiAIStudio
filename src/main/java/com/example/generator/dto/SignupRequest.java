package com.example.generator.dto;

import lombok.Data;

import java.util.Set;

@Data
public class SignupRequest {

    private String username;
    private String password;
    private String firstname;
    private String lastname;
    private String emailId;
    private Set<String> roles; // Optional, can default to "USER"
}

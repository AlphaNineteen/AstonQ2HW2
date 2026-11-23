package com.example.userservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;

public record UpsertUserRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        @Min(0) Integer age) {}
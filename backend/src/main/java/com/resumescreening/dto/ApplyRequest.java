package com.resumescreening.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ApplyRequest(
        @NotBlank(message = "Name is required")
        String name,
        @NotBlank(message = "Phone number is required")
        String phone,
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,
        Double cgpa,
        String course,
        /** Optional: replaces the stored resume when provided. */
        String resumeText
) {}

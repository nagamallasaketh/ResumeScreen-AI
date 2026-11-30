package com.resumescreening.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record JobPostingRequest(
        @NotBlank(message = "Title is required")
        String title,
        @NotBlank(message = "Company name is required")
        String companyName,
        String description,
        @NotBlank(message = "Required skills are required (comma separated)")
        String requiredSkills,
        @Min(value = 0, message = "Threshold must be >= 0")
        double shortlistThreshold,
        /** Human-readable work location, e.g. "Tech Solutions, near ORR, Nanakramguda, Hyderabad" */
        String location,
        /** Exact location as a map link (Google Maps URL) */
        String mapLink
) {}

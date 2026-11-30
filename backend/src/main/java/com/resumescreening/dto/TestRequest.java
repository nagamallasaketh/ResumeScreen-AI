package com.resumescreening.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TestRequest(
        @NotNull(message = "Job id is required")
        Long jobId,
        @NotBlank(message = "Title is required")
        String title,
        @Min(value = 1, message = "Duration must be at least 1 minute")
        int durationMinutes,
        double cutoffMarks,
        double totalMarks
) {}

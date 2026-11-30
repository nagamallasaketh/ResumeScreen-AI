package com.resumescreening.dto;

import jakarta.validation.constraints.NotBlank;

public record ResumeTextRequest(
        @NotBlank(message = "Resume text is required")
        String resumeText
) {}

package com.resumescreening.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record QuestionRequest(
        @NotBlank(message = "Question text is required")
        String text,
        @NotBlank String optionA,
        @NotBlank String optionB,
        @NotBlank String optionC,
        @NotBlank String optionD,
        @NotBlank
        @Pattern(regexp = "[A-Da-d]", message = "Correct option must be A, B, C or D")
        String correctOption,
        double marks
) {}

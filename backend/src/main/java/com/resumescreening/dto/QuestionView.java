package com.resumescreening.dto;

/** Question as seen by a student — no correct answer. */
public record QuestionView(
        Long id,
        String text,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        double marks
) {}

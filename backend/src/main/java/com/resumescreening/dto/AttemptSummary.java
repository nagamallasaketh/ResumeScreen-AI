package com.resumescreening.dto;

import java.time.LocalDateTime;

/** Student's own attempt history — submission facts only: attempted count,
 *  never score, cutoff or verdict. */
public record AttemptSummary(
        Long attemptId,
        Long testId,
        String testTitle,
        int answeredQuestions,
        int totalQuestions,
        boolean submitted,
        LocalDateTime submittedAt
) {}

package com.resumescreening.dto;

/** What the student sees after submitting: only "test submitted" plus how many
 *  questions they attempted out of the total. No score, no cutoff, no verdict —
 *  the result is decided by the recruiter, who notifies them. */
public record TestResultResponse(
        Long attemptId,
        Long testId,
        String testTitle,
        int answeredQuestions,
        int totalQuestions
) {}

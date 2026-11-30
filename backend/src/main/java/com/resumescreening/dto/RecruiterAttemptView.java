package com.resumescreening.dto;

public record RecruiterAttemptView(
        Long attemptId,
        Long studentId,
        String studentName,
        double score,
        double totalMarks,
        double cutoffMarks,
        boolean passed,
        boolean submitted,
        boolean resultNotified
) {}

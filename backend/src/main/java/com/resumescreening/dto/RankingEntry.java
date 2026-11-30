package com.resumescreening.dto;

public record RankingEntry(
        Long studentId,
        String studentName,
        String college,
        double matchScore,
        String matchedSkills,
        boolean shortlisted,
        boolean shortlistNotified,
        String applicantPhone,
        String applicantEmail,
        Double applicantCgpa,
        String applicantCourse,
        java.time.LocalDateTime appliedAt
) {}

package com.resumescreening.dto;

public record OverviewStats(
        long totalUsers,
        long totalStudents,
        long totalRecruiters,
        long totalJobs,
        long totalTests,
        long totalAttempts,
        long totalApplications,
        long totalShortlisted,
        long totalPassed
) {}

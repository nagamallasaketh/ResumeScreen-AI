package com.resumescreening.dto;

import java.util.List;

public record JobMatchResponse(
        Long jobId,
        String title,
        String companyName,
        String description,
        String requiredSkills,
        String location,
        String mapLink,
        boolean applied,
        double matchScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        boolean shortlisted
) {}

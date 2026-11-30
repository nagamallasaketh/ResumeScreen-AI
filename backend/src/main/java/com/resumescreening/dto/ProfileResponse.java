package com.resumescreening.dto;

import java.util.List;

public record ProfileResponse(
        String name,
        String email,
        String phone,
        String college,
        String degree,
        Integer graduationYear,
        Double cgpa,
        boolean resumePresent,
        List<String> extractedSkills
) {}

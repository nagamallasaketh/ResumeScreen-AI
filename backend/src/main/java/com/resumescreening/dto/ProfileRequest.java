package com.resumescreening.dto;

public record ProfileRequest(
        String phone,
        String college,
        String degree,
        Integer graduationYear,
        Double cgpa
) {}

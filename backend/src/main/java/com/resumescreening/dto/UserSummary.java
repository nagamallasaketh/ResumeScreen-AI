package com.resumescreening.dto;

public record UserSummary(
        Long id,
        String name,
        String email,
        String role
) {}

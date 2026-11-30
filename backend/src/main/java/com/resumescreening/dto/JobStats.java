package com.resumescreening.dto;

public record JobStats(
        long applied,
        long shortlisted,
        long attempted,
        double avgScore
) {}

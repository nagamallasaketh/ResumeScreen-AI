package com.resumescreening.dto;

import java.time.LocalDateTime;
import java.util.List;

public record StartTestResponse(
        Long attemptId,
        String title,
        int durationMinutes,
        LocalDateTime endsAt,
        List<QuestionView> questions
) {}

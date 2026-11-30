package com.resumescreening.dto;

import java.util.Map;

public record SubmitTestRequest(
        /** questionId -> chosen option ("A".."D") */
        Map<Long, String> answers
) {}

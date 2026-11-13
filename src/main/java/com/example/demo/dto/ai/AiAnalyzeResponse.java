package com.example.demo.dto.ai;

import com.example.demo.entity.enums.GrievancePriority;
import com.example.demo.entity.enums.Sentiment;

/** Response from AI microservice. All fields nullable so the backend tolerates partial responses. */
public record AiAnalyzeResponse(
        String suggestedDepartment,
        GrievancePriority suggestedPriority,
        Sentiment sentiment,
        String summary,
        Double confidence
) {}

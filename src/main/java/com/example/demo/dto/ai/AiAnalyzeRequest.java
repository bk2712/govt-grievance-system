package com.example.demo.dto.ai;

/** Payload sent from the Spring backend to the AI microservice. */
public record AiAnalyzeRequest(
        String grievanceId,
        String title,
        String description,
        String imageUrl         // nullable; when null the AI service skips vision captioning
) {}

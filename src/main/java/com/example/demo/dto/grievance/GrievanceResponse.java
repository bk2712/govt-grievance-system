package com.example.demo.dto.grievance;

import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;
import com.example.demo.entity.enums.Sentiment;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

/**
 * Full grievance representation. The {@code ai*} fields are null until the
 * AI microservice has analyzed the submission.
 */
public record GrievanceResponse(
        UUID id,
        UUID userId,
        String submittedByName,
        String title,
        String description,
        Integer departmentId,
        String departmentName,
        GrievancePriority priority,
        ApplicationStatus status,
        UUID assignedOfficerId,
        String assignedOfficerName,
        Integer slaHours,
        Timestamp slaDeadline,
        Timestamp createdAt,
        Timestamp updatedAt,
        Timestamp resolvedAt,
        Timestamp closedAt,
        String otherDetails,

        // AI suggestions
        String aiSuggestedDepartment,
        GrievancePriority aiSuggestedPriority,
        Sentiment aiSentiment,
        String aiSummary,
        Double aiConfidence,
        Timestamp aiAnalyzedAt,

        /** File attachments uploaded with the grievance. May be empty. */
        List<AttachmentResponse> attachments
) {}

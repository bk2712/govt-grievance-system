package com.example.demo.dto.grievance;

import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;

import java.sql.Timestamp;
import java.util.UUID;

/** Lightweight list representation (used in dashboards + queues). */
public record GrievanceSummary(
        UUID id,
        String title,
        ApplicationStatus status,
        GrievancePriority priority,
        Integer departmentId,
        String departmentName,
        UUID assignedOfficerId,
        Timestamp createdAt,
        Timestamp updatedAt
) {}

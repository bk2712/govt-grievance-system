package com.example.demo.dto.grievance;

import com.example.demo.entity.enums.ApplicationStatus;

import java.sql.Timestamp;
import java.util.UUID;

public record StatusHistoryEntry(
        UUID id,
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        String remarks,
        UUID changedById,
        String changedByName,
        Timestamp changedAt
) {}

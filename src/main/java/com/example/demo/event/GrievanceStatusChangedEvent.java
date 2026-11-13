package com.example.demo.event;

import com.example.demo.entity.enums.ApplicationStatus;

import java.util.UUID;

public record GrievanceStatusChangedEvent(
        UUID grievanceId,
        UUID citizenUserId,
        UUID changedByUserId,
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        String remarks
) {}

package com.example.demo.dto.grievance;

import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;

import java.sql.Timestamp;
import java.util.UUID;

/** Query-parameters-backed filter used by officers and admins to search grievances. */
public record GrievanceFilter(
        ApplicationStatus status,
        GrievancePriority priority,
        Integer departmentId,
        UUID assignedOfficerId,
        String search,            // text search across title + description
        Timestamp from,
        Timestamp to
) {}

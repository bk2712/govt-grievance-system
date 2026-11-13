package com.example.demo.dto.grievance;

import com.example.demo.entity.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GrievanceStatusUpdateRequest(
        @NotNull ApplicationStatus newStatus,
        @Size(max = 2000) String remarks
) {}

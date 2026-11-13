package com.example.demo.dto.grievance;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GrievanceAssignRequest(
        @NotNull UUID officerId,
        String remarks
) {}

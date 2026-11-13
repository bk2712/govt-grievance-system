package com.example.demo.dto.grievance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GrievanceRemarkRequest(
        @NotBlank @Size(min = 1, max = 2000) String body,
        boolean internal
) {}

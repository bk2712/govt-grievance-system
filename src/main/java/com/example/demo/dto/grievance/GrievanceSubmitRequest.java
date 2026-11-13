package com.example.demo.dto.grievance;

import com.example.demo.entity.enums.GrievancePriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GrievanceSubmitRequest(
        @NotBlank @Size(min = 5, max = 200) String title,
        @NotBlank @Size(min = 20, max = 5000) String description,
        Integer departmentId,
        GrievancePriority priority,
        @Size(max = 1024) String otherDetails
) {}

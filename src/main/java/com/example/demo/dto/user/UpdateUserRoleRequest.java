package com.example.demo.dto.user;

import com.example.demo.entity.enums.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull Role role,
        Integer departmentId,         // required when promoting to OFFICER
        String designation
) {}

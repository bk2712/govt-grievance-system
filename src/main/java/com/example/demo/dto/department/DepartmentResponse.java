package com.example.demo.dto.department;

public record DepartmentResponse(
        Integer id,
        String code,
        String name,
        String description,
        boolean active
) {}

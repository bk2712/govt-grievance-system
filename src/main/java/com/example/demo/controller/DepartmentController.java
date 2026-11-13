package com.example.demo.controller;

import com.example.demo.dao.DepartmentRepo;
import com.example.demo.dto.department.DepartmentResponse;
import com.example.demo.mapper.DepartmentMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Department catalogue — readable by any authenticated user because citizens need
 * the list to pick a department when submitting a grievance.
 * Admin-only mutations stay under {@code /api/v1/admin/departments}.
 */
@RestController
@RequestMapping("/api/v1/departments")
@Tag(name = "departments", description = "Department catalogue")
@SecurityRequirement(name = "bearer-jwt")
public class DepartmentController {

    private final DepartmentRepo departmentRepo;
    private final DepartmentMapper mapper;

    public DepartmentController(DepartmentRepo departmentRepo, DepartmentMapper mapper) {
        this.departmentRepo = departmentRepo;
        this.mapper = mapper;
    }

    @Operation(summary = "List all active departments")
    @GetMapping
    public List<DepartmentResponse> list() {
        return departmentRepo.findByIsActiveTrue().stream()
                .map(mapper::toResponse)
                .toList();
    }
}

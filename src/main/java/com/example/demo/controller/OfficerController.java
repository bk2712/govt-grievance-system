package com.example.demo.controller;

import com.example.demo.dto.common.PageResponse;
import com.example.demo.dto.grievance.GrievanceAssignRequest;
import com.example.demo.dto.grievance.GrievanceResponse;
import com.example.demo.dto.grievance.GrievanceStatusUpdateRequest;
import com.example.demo.dto.grievance.GrievanceSummary;
import com.example.demo.entity.Users;
import com.example.demo.service.GrievanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Officer triage endpoints. All methods require ROLE_OFFICER or ROLE_ADMIN. */
@RestController
@RequestMapping("/api/v1/officer")
@PreAuthorize("hasAnyRole('OFFICER','ADMIN')")
@Tag(name = "officer", description = "Officer grievance triage")
@SecurityRequirement(name = "bearer-jwt")
public class OfficerController {

    private final GrievanceService grievanceService;

    public OfficerController(GrievanceService grievanceService) {
        this.grievanceService = grievanceService;
    }

    @Operation(summary = "Grievances assigned to the authenticated officer")
    @GetMapping("/grievances/assigned")
    public PageResponse<GrievanceSummary> myQueue(@AuthenticationPrincipal Users officer, Pageable pageable) {
        return grievanceService.listAssignedToOfficer(officer.getId(), pageable);
    }

    @Operation(summary = "Open (unassigned) grievances in the officer's own department — the pool to pick up from")
    @GetMapping("/grievances/open")
    public PageResponse<GrievanceSummary> openQueue(@AuthenticationPrincipal Users officer, Pageable pageable) {
        return grievanceService.listOpenInOfficerDepartment(officer.getId(), pageable);
    }

    @Operation(summary = "Update grievance status (SUBMITTED→UNDER_REVIEW→IN_PROGRESS→RESOLVED, etc.)")
    @PatchMapping("/grievances/{id}/status")
    public GrievanceResponse updateStatus(@PathVariable UUID id,
                                          @Valid @RequestBody GrievanceStatusUpdateRequest body,
                                          @AuthenticationPrincipal Users officer) {
        return grievanceService.updateStatus(id, officer, body);
    }

    @Operation(summary = "Self-assign or reassign a grievance to a different officer")
    @PostMapping("/grievances/{id}/assign")
    public GrievanceResponse assign(@PathVariable UUID id,
                                    @Valid @RequestBody GrievanceAssignRequest body,
                                    @AuthenticationPrincipal Users officer) {
        return grievanceService.assignOfficer(id, officer, body.officerId(), body.remarks());
    }
}

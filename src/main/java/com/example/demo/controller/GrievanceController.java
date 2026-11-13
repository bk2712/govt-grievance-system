package com.example.demo.controller;

import com.example.demo.dto.common.PageResponse;
import com.example.demo.dto.grievance.GrievanceFilter;
import com.example.demo.dto.grievance.GrievanceRemarkRequest;
import com.example.demo.dto.grievance.GrievanceResponse;
import com.example.demo.dto.grievance.GrievanceSubmitRequest;
import com.example.demo.dto.grievance.GrievanceSummary;
import com.example.demo.dto.grievance.RemarkResponse;
import com.example.demo.dto.grievance.StatusHistoryEntry;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;
import com.example.demo.exception.UnauthorizedException;
import com.example.demo.service.GrievanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

/**
 * Citizen-facing grievance endpoints. Officers and admins hit {@code /api/v1/officer/**}
 * and {@code /api/v1/admin/**} respectively.
 */
@RestController
@RequestMapping("/api/v1/grievance")
@Tag(name = "grievance", description = "Submit and track grievances")
@SecurityRequirement(name = "bearer-jwt")
public class GrievanceController {

    private final GrievanceService grievanceService;

    public GrievanceController(GrievanceService grievanceService) {
        this.grievanceService = grievanceService;
    }

    @Operation(summary = "Submit a new grievance with optional attachments")
    @PostMapping(value = "/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GrievanceResponse> submit(
            @AuthenticationPrincipal Users author,
            @RequestPart("grievance") @Valid GrievanceSubmitRequest request,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents) {
        requireAuth(author);
        return ResponseEntity.ok(grievanceService.submit(author, request, documents));
    }

    @Operation(summary = "Get my grievances (citizen view)")
    @GetMapping
    public PageResponse<GrievanceSummary> myGrievances(
            @AuthenticationPrincipal Users user,
            Pageable pageable) {
        requireAuth(user);
        return grievanceService.listForUser(user.getId(), pageable);
    }

    @Operation(summary = "Get a single grievance (full detail incl. AI suggestions)")
    @GetMapping("/{id}")
    public GrievanceResponse get(@PathVariable UUID id, @AuthenticationPrincipal Users user) {
        requireAuth(user);
        return grievanceService.getById(id);
    }

    @Operation(summary = "Status change history for a grievance")
    @GetMapping("/{id}/history")
    public List<StatusHistoryEntry> history(@PathVariable UUID id, @AuthenticationPrincipal Users user) {
        requireAuth(user);
        return grievanceService.getStatusHistory(id);
    }

    @Operation(summary = "Remarks on a grievance (public remarks only for citizens)")
    @GetMapping("/{id}/remarks")
    public List<RemarkResponse> remarks(@PathVariable UUID id, @AuthenticationPrincipal Users user) {
        requireAuth(user);
        boolean includeInternal = user.getRole() != null
                && !"CITIZEN".equals(user.getRole().name());
        return grievanceService.getRemarks(id, includeInternal);
    }

    @Operation(summary = "Add a remark to a grievance")
    @PostMapping("/{id}/remarks")
    public RemarkResponse addRemark(@PathVariable UUID id,
                                    @Valid @RequestBody GrievanceRemarkRequest body,
                                    @AuthenticationPrincipal Users user) {
        requireAuth(user);
        return grievanceService.addRemark(id, user, body);
    }

    @Operation(summary = "Search grievances with filters")
    @GetMapping("/search")
    public PageResponse<GrievanceSummary> search(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) GrievancePriority priority,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) UUID assignedOfficerId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Timestamp from,
            @RequestParam(required = false) Timestamp to,
            Pageable pageable,
            @AuthenticationPrincipal Users user) {
        requireAuth(user);
        GrievanceFilter filter = new GrievanceFilter(status, priority, departmentId,
                assignedOfficerId, search, from, to);
        return grievanceService.search(filter, pageable);
    }

    private void requireAuth(Users u) {
        if (u == null) throw new UnauthorizedException("Authentication required");
    }
}

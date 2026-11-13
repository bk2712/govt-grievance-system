package com.example.demo.service;

import com.example.demo.dto.common.PageResponse;
import com.example.demo.dto.grievance.GrievanceFilter;
import com.example.demo.dto.grievance.GrievanceRemarkRequest;
import com.example.demo.dto.grievance.GrievanceResponse;
import com.example.demo.dto.grievance.GrievanceStatusUpdateRequest;
import com.example.demo.dto.grievance.GrievanceSubmitRequest;
import com.example.demo.dto.grievance.GrievanceSummary;
import com.example.demo.dto.grievance.RemarkResponse;
import com.example.demo.dto.grievance.StatusHistoryEntry;
import com.example.demo.entity.Users;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface GrievanceService {

    GrievanceResponse submit(Users author, GrievanceSubmitRequest request, List<MultipartFile> documents);

    GrievanceResponse getById(UUID id);

    PageResponse<GrievanceSummary> listForUser(UUID userId, Pageable pageable);

    PageResponse<GrievanceSummary> search(GrievanceFilter filter, Pageable pageable);

    PageResponse<GrievanceSummary> listAssignedToOfficer(UUID officerId, Pageable pageable);

    /** Unassigned grievances in the officer's own department — the "pool" officers pull from. */
    PageResponse<GrievanceSummary> listOpenInOfficerDepartment(UUID officerId, Pageable pageable);

    GrievanceResponse updateStatus(UUID grievanceId, Users actor, GrievanceStatusUpdateRequest request);

    GrievanceResponse assignOfficer(UUID grievanceId, Users actor, UUID officerId, String remarks);

    RemarkResponse addRemark(UUID grievanceId, Users author, GrievanceRemarkRequest request);

    List<StatusHistoryEntry> getStatusHistory(UUID grievanceId);

    List<RemarkResponse> getRemarks(UUID grievanceId, boolean includeInternal);
}

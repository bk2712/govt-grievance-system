package com.example.demo.service;

import com.example.demo.aiclient.AiClient;
import com.example.demo.dao.AttachmentRepo;
import com.example.demo.dao.DepartmentRepo;
import com.example.demo.dao.GrievanceDetailsRepo;
import com.example.demo.dao.GrievanceRemarkRepo;
import com.example.demo.dao.GrievanceStatusHistoryRepo;
import com.example.demo.dao.OfficerProfileRepo;
import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.dto.ai.AiAnalyzeRequest;
import com.example.demo.dto.ai.AiAnalyzeResponse;
import com.example.demo.dto.common.PageResponse;
import com.example.demo.dto.grievance.GrievanceFilter;
import com.example.demo.dto.grievance.GrievanceRemarkRequest;
import com.example.demo.dto.grievance.GrievanceResponse;
import com.example.demo.dto.grievance.GrievanceStatusUpdateRequest;
import com.example.demo.dto.grievance.GrievanceSubmitRequest;
import com.example.demo.dto.grievance.GrievanceSummary;
import com.example.demo.dto.grievance.RemarkResponse;
import com.example.demo.dto.grievance.StatusHistoryEntry;
import com.example.demo.entity.Department;
import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.GrievanceRemark;
import com.example.demo.entity.GrievanceStatusHistory;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.Role;
import com.example.demo.event.GrievanceStatusChangedEvent;
import com.example.demo.event.GrievanceSubmittedEvent;
import com.example.demo.event.OfficerAssignedEvent;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.InvalidStatusTransitionException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.mapper.GrievanceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Grievance lifecycle service. Enforces state-machine transitions, writes immutable audit rows
 * for every change, publishes domain events for the WebSocket notifier, and kicks off async
 * AI analysis after submission.
 */
@Service
public class GrievanceServiceImpl implements GrievanceService {

    private static final Logger LOG = LoggerFactory.getLogger(GrievanceServiceImpl.class);

    private final GrievanceDetailsRepo grievanceRepo;
    private final GrievanceStatusHistoryRepo historyRepo;
    private final GrievanceRemarkRepo remarkRepo;
    private final UserRegLoginRepo userRepo;
    private final DepartmentRepo departmentRepo;
    private final AttachmentRepo attachmentRepo;
    private final OfficerProfileRepo officerProfileRepo;
    private final CloudinaryServiceImpl cloudinaryService;
    private final GrievanceMapper mapper;
    private final AiClient aiClient;
    private final AiAnalysisAsyncService aiAnalysisAsyncService;
    private final ApplicationEventPublisher events;

    public GrievanceServiceImpl(GrievanceDetailsRepo grievanceRepo,
                                GrievanceStatusHistoryRepo historyRepo,
                                GrievanceRemarkRepo remarkRepo,
                                UserRegLoginRepo userRepo,
                                DepartmentRepo departmentRepo,
                                AttachmentRepo attachmentRepo,
                                OfficerProfileRepo officerProfileRepo,
                                CloudinaryServiceImpl cloudinaryService,
                                GrievanceMapper mapper,
                                AiClient aiClient,
                                AiAnalysisAsyncService aiAnalysisAsyncService,
                                ApplicationEventPublisher events) {
        this.grievanceRepo = grievanceRepo;
        this.historyRepo = historyRepo;
        this.remarkRepo = remarkRepo;
        this.userRepo = userRepo;
        this.departmentRepo = departmentRepo;
        this.attachmentRepo = attachmentRepo;
        this.officerProfileRepo = officerProfileRepo;
        this.cloudinaryService = cloudinaryService;
        this.mapper = mapper;
        this.aiClient = aiClient;
        this.aiAnalysisAsyncService = aiAnalysisAsyncService;
        this.events = events;
    }

    // ========= Submission ==================================================

    @Override
    @Transactional
    public GrievanceResponse submit(Users author, GrievanceSubmitRequest request, List<MultipartFile> documents) {
        GrievanceDetails g = new GrievanceDetails();
        g.setUsers(author);
        g.setTitle(request.title());
        g.setDescription(request.description());
        g.setDeptId(request.departmentId());
        g.setPriority(request.priority());
        g.setStatus(ApplicationStatus.SUBMITTED);
        g.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        g.setOtherDetails(request.otherDetails());
        g = grievanceRepo.save(g);

        appendHistory(g, null, ApplicationStatus.SUBMITTED, author, "Submitted by citizen");

        String firstImageUrl = null;
        if (documents != null) {
            for (MultipartFile doc : documents) {
                if (doc == null || doc.isEmpty()) continue;
                String url = cloudinaryService.uploadAndSaveFile(g, doc);
                if (firstImageUrl == null && doc.getContentType() != null
                        && doc.getContentType().startsWith("image/")) {
                    firstImageUrl = url;
                }
            }
        }

        events.publishEvent(new GrievanceSubmittedEvent(g.getId(), author.getId(), g.getDeptId()));
        // Fire AI analysis in the background — never block the submission response on it.
        // WHY delegate to a separate bean: @Async only works through Spring's proxy; a self-call
        // on `this` would run the AI call synchronously and block the HTTP response for 10-15s.
        aiAnalysisAsyncService.analyze(g.getId(), request.title(), request.description(), firstImageUrl);

        return toResponse(g);
    }

    // ========= Queries =====================================================

    @Override
    @Transactional(readOnly = true)
    public GrievanceResponse getById(UUID id) {
        GrievanceDetails g = grievanceRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance", id));
        return toResponse(g);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GrievanceSummary> listForUser(UUID userId, Pageable pageable) {
        Page<GrievanceDetails> page = grievanceRepo.findByUserId(userId, pageable);
        return PageResponse.of(page.map(g -> enrichSummary(mapper.toSummary(g), g)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GrievanceSummary> search(GrievanceFilter filter, Pageable pageable) {
        Page<GrievanceDetails> page = grievanceRepo.findAll(GrievanceSpecifications.withFilter(filter), pageable);
        return PageResponse.of(page.map(g -> enrichSummary(mapper.toSummary(g), g)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GrievanceSummary> listAssignedToOfficer(UUID officerId, Pageable pageable) {
        Page<GrievanceDetails> page = grievanceRepo.findByAssignedOfficer_Id(officerId, pageable);
        return PageResponse.of(page.map(g -> enrichSummary(mapper.toSummary(g), g)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GrievanceSummary> listOpenInOfficerDepartment(UUID officerId, Pageable pageable) {
        // Lookup the officer's department from their officer_profile row.
        Integer deptId = officerProfileRepo.findByUser_Id(officerId)
                .map(p -> p.getDepartment() == null ? null : p.getDepartment().getId())
                .orElse(null);
        if (deptId == null) {
            return new PageResponse<>(java.util.List.of(), 0, pageable.getPageSize(), 0, 0, true, true);
        }
        Page<GrievanceDetails> page =
                grievanceRepo.findByDeptIdAndAssignedOfficerIsNull(deptId, pageable);
        return PageResponse.of(page.map(g -> enrichSummary(mapper.toSummary(g), g)));
    }

    // ========= Lifecycle mutations =========================================

    @Override
    @Transactional
    public GrievanceResponse updateStatus(UUID grievanceId, Users actor, GrievanceStatusUpdateRequest request) {
        GrievanceDetails g = grievanceRepo.findById(grievanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance", grievanceId));

        ApplicationStatus from = g.getStatus();
        ApplicationStatus to = request.newStatus();
        if (!from.canTransitionTo(to)) {
            throw new InvalidStatusTransitionException(from, to);
        }
        // WHY: Officers may only update grievances assigned to them. Admins bypass this.
        if (actor.getRole() == Role.OFFICER
                && (g.getAssignedOfficer() == null || !g.getAssignedOfficer().getId().equals(actor.getId()))) {
            throw new ForbiddenException("You can only update grievances assigned to you.");
        }

        g.setStatus(to);
        g.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
        g.setUpdatedBy(actor.getEmail());
        if (to == ApplicationStatus.RESOLVED) g.setResolvedAt(g.getUpdatedAt());
        if (to == ApplicationStatus.CLOSED)   g.setClosedAt(g.getUpdatedAt());
        grievanceRepo.save(g);

        appendHistory(g, from, to, actor, request.remarks());

        events.publishEvent(new GrievanceStatusChangedEvent(
                g.getId(),
                g.getUsers() == null ? null : g.getUsers().getId(),
                actor.getId(), from, to, request.remarks()));

        return toResponse(g);
    }

    @Override
    @Transactional
    public GrievanceResponse assignOfficer(UUID grievanceId, Users actor, UUID officerId, String remarks) {
        GrievanceDetails g = grievanceRepo.findById(grievanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance", grievanceId));
        Users officer = userRepo.findById(officerId)
                .orElseThrow(() -> new ResourceNotFoundException("Officer", officerId));
        if (officer.getRole() != Role.OFFICER) {
            throw new BadRequestException("User " + officerId + " is not an OFFICER.");
        }

        ApplicationStatus from = g.getStatus();
        ApplicationStatus to = (from == ApplicationStatus.ASSIGNED) ? from : ApplicationStatus.ASSIGNED;
        if (from != to && !from.canTransitionTo(to)) {
            throw new InvalidStatusTransitionException(from, to);
        }

        g.setAssignedOfficer(officer);
        g.setStatus(to);
        g.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
        g.setUpdatedBy(actor.getEmail());
        grievanceRepo.save(g);

        appendHistory(g, from, to, actor,
                "Assigned to officer " + officer.getEmail()
                        + (remarks == null || remarks.isBlank() ? "" : ": " + remarks));

        events.publishEvent(new OfficerAssignedEvent(g.getId(), officer.getId(), actor.getId()));
        if (from != to) {
            events.publishEvent(new GrievanceStatusChangedEvent(
                    g.getId(),
                    g.getUsers() == null ? null : g.getUsers().getId(),
                    actor.getId(), from, to, remarks));
        }
        return toResponse(g);
    }

    // ========= Remarks + history ===========================================

    @Override
    @Transactional
    public RemarkResponse addRemark(UUID grievanceId, Users author, GrievanceRemarkRequest request) {
        GrievanceDetails g = grievanceRepo.findById(grievanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Grievance", grievanceId));
        if (request.internal() && author.getRole() == Role.CITIZEN) {
            throw new ForbiddenException("Citizens cannot post internal remarks.");
        }
        GrievanceRemark remark = new GrievanceRemark();
        remark.setGrievance(g);
        remark.setAuthor(author);
        remark.setBody(request.body());
        remark.setInternal(request.internal());
        remark.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        remark = remarkRepo.save(remark);
        return mapper.toRemarkResponse(remark);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StatusHistoryEntry> getStatusHistory(UUID grievanceId) {
        return historyRepo.findByGrievance_IdOrderByChangedAtAsc(grievanceId).stream()
                .map(mapper::toHistoryEntry)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RemarkResponse> getRemarks(UUID grievanceId, boolean includeInternal) {
        var remarks = includeInternal
                ? remarkRepo.findByGrievance_IdOrderByCreatedAtAsc(grievanceId)
                : remarkRepo.findByGrievance_IdAndIsInternalFalseOrderByCreatedAtAsc(grievanceId);
        return remarks.stream().map(mapper::toRemarkResponse).toList();
    }

    // ========= AI integration ==============================================

    /**
     * Fire-and-forget AI classification. Runs on the global {@code TaskExecutor} so the
     * submission response returns immediately even if the AI service is slow.
     */
    // AI analysis moved to AiAnalysisAsyncService so @Async actually applies via Spring's proxy.

    // ========= Helpers =====================================================

    private void appendHistory(GrievanceDetails g, ApplicationStatus from, ApplicationStatus to,
                               Users actor, String remarks) {
        GrievanceStatusHistory h = new GrievanceStatusHistory();
        h.setGrievance(g);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(actor);
        h.setRemarks(remarks);
        h.setChangedAt(new Timestamp(System.currentTimeMillis()));
        historyRepo.save(h);
    }

    private GrievanceResponse toResponse(GrievanceDetails g) {
        GrievanceResponse base = mapper.toResponse(g);
        String deptName = Optional.ofNullable(g.getDeptId())
                .flatMap(departmentRepo::findById)
                .map(Department::getName)
                .orElse(null);
        var attachments = attachmentRepo.findByGrievanceDetails_IdOrderByCreatedAtAsc(g.getId())
                .stream().map(mapper::toAttachment).toList();
        return new GrievanceResponse(
                base.id(), base.userId(), base.submittedByName(),
                base.title(), base.description(),
                base.departmentId(), deptName,
                base.priority(), base.status(),
                base.assignedOfficerId(), base.assignedOfficerName(),
                base.slaHours(), base.slaDeadline(),
                base.createdAt(), base.updatedAt(),
                base.resolvedAt(), base.closedAt(),
                base.otherDetails(),
                base.aiSuggestedDepartment(), base.aiSuggestedPriority(),
                base.aiSentiment(), base.aiSummary(), base.aiConfidence(), base.aiAnalyzedAt(),
                attachments
        );
    }

    private GrievanceSummary enrichSummary(GrievanceSummary base, GrievanceDetails g) {
        String deptName = Optional.ofNullable(g.getDeptId())
                .flatMap(departmentRepo::findById)
                .map(Department::getName)
                .orElse(null);
        return new GrievanceSummary(
                base.id(), base.title(), base.status(), base.priority(),
                base.departmentId(), deptName,
                base.assignedOfficerId(), base.createdAt(), base.updatedAt()
        );
    }
}

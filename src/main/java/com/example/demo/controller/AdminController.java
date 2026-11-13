package com.example.demo.controller;

import com.example.demo.dao.DepartmentRepo;
import com.example.demo.dao.OfficerProfileRepo;
import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.dto.common.PageResponse;
import com.example.demo.dto.department.DepartmentResponse;
import com.example.demo.dto.grievance.GrievanceFilter;
import com.example.demo.dto.grievance.GrievanceResponse;
import com.example.demo.dto.grievance.GrievanceSummary;
import com.example.demo.dto.user.CreateStaffRequest;
import com.example.demo.dto.user.UpdateUserRoleRequest;
import com.example.demo.dto.user.UserResponse;
import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;
import com.example.demo.service.GrievanceService;
import org.springframework.data.domain.Pageable;
import com.example.demo.entity.Department;
import com.example.demo.entity.OfficerProfile;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.Role;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.ConflictException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.mapper.DepartmentMapper;
import com.example.demo.mapper.UserMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

/** Admin-only endpoints for user and department management. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "admin", description = "Admin — user & department management")
@SecurityRequirement(name = "bearer-jwt")
public class AdminController {

    private final UserRegLoginRepo userRepo;
    private final OfficerProfileRepo officerRepo;
    private final DepartmentRepo departmentRepo;
    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final PasswordEncoder passwordEncoder;
    private final GrievanceService grievanceService;

    public AdminController(UserRegLoginRepo userRepo, OfficerProfileRepo officerRepo,
                           DepartmentRepo departmentRepo, UserMapper userMapper,
                           DepartmentMapper departmentMapper, PasswordEncoder passwordEncoder,
                           GrievanceService grievanceService) {
        this.userRepo = userRepo;
        this.officerRepo = officerRepo;
        this.departmentRepo = departmentRepo;
        this.userMapper = userMapper;
        this.departmentMapper = departmentMapper;
        this.passwordEncoder = passwordEncoder;
        this.grievanceService = grievanceService;
    }

    // ---- Users -------------------------------------------------------
    @Operation(summary = "List all users (paginated, optionally filtered by role)")
    @GetMapping("/users")
    public PageResponse<UserResponse> listUsers(@RequestParam(required = false) Role role, Pageable pageable) {
        Page<Users> page = (role == null)
                ? userRepo.findAll(pageable)
                : userRepo.findByRole(role, pageable);
        return PageResponse.of(page, userMapper::toResponse);
    }

    @Operation(summary = "Promote/demote a user. If promoting to OFFICER, creates an officer_profile row.")
    @PatchMapping("/users/{id}/role")
    public UserResponse updateRole(@PathVariable UUID id, @Valid @RequestBody UpdateUserRoleRequest body) {
        Users user = userRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        user.setRole(body.role());
        user.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
        userRepo.save(user);

        if (body.role() == Role.OFFICER) {
            if (body.departmentId() == null) {
                throw new BadRequestException("departmentId is required when promoting a user to OFFICER");
            }
            Department dept = departmentRepo.findById(body.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", body.departmentId()));
            OfficerProfile profile = officerRepo.findByUser_Id(id).orElseGet(() -> {
                OfficerProfile p = new OfficerProfile();
                p.setUser(user);
                p.setCreatedAt(new Timestamp(System.currentTimeMillis()));
                return p;
            });
            profile.setDepartment(dept);
            profile.setDesignation(body.designation());
            profile.setIsActive(true);
            profile.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
            officerRepo.save(profile);
        }
        return userMapper.toResponse(user);
    }

    @Operation(summary = "Create a staff user (OFFICER or ADMIN) directly — bypasses the citizen signup flow.")
    @PostMapping("/users")
    public ResponseEntity<UserResponse> createStaff(@Valid @RequestBody CreateStaffRequest body) {
        if (body.role() == Role.CITIZEN) {
            throw new BadRequestException("Use /register for citizen signup; this endpoint is for staff only.");
        }
        if (userRepo.findIfUserExists(body.email())) {
            throw new ConflictException("A user with that email already exists.");
        }
        if (body.role() == Role.OFFICER && body.departmentId() == null) {
            throw new BadRequestException("departmentId is required when creating an OFFICER.");
        }

        Users user = new Users();
        user.setEmail(body.email());
        user.setPassword(passwordEncoder.encode(body.temporaryPassword()));
        user.setFirstname(body.firstname());
        user.setLastname(body.lastname());
        user.setPhone(body.phone());
        user.setRole(body.role());
        user.setEnabled(true);                           // admin provision = already verified
        user.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        user = userRepo.save(user);

        if (body.role() == Role.OFFICER) {
            Department dept = departmentRepo.findById(body.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", body.departmentId()));
            OfficerProfile profile = new OfficerProfile();
            profile.setUser(user);
            profile.setDepartment(dept);
            profile.setDesignation(body.designation());
            profile.setIsActive(true);
            profile.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            officerRepo.save(profile);
        }
        return ResponseEntity.status(201).body(userMapper.toResponse(user));
    }

    @Operation(summary = "Enable/disable a user account")
    @PatchMapping("/users/{id}/enabled")
    public UserResponse setEnabled(@PathVariable UUID id, @RequestParam boolean enabled) {
        Users u = userRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
        u.setEnabled(enabled);
        userRepo.save(u);
        return userMapper.toResponse(u);
    }

    // ---- Departments ------------------------------------------------
    @Operation(summary = "List all departments")
    @GetMapping("/departments")
    public List<DepartmentResponse> listDepartments() {
        return departmentRepo.findAll().stream().map(departmentMapper::toResponse).toList();
    }

    // ---- Grievances (admin oversight) -------------------------------
    @Operation(summary = "List all grievances across the system (paginated, with filters)")
    @GetMapping("/grievances")
    public PageResponse<GrievanceSummary> listGrievances(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) GrievancePriority priority,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        GrievanceFilter filter = new GrievanceFilter(status, priority, departmentId, null,
                search, null, null);
        return grievanceService.search(filter, pageable);
    }

    @Operation(summary = "Get a single grievance by id (admin view — full detail incl. internal remarks)")
    @GetMapping("/grievances/{id}")
    public GrievanceResponse getGrievance(@PathVariable UUID id) {
        return grievanceService.getById(id);
    }
}

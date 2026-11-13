package com.example.demo.entity;

import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;
import com.example.demo.entity.enums.Sentiment;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "user_applications")
public class GrievanceDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users users;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "department_id")
    private Integer deptId;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private GrievancePriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ApplicationStatus status = ApplicationStatus.DRAFT;

    /** Legacy integer field — superseded by {@link #assignedOfficer}. Kept for backward compat. */
    private Integer assignee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_officer_id", referencedColumnName = "id")
    private Users assignedOfficer;

    @Column(name = "sla_hours")
    private Integer slaHours;

    @Column(name = "sla_deadline")
    private Timestamp slaDeadline;

    @Column(name = "resolved_at")
    private Timestamp resolvedAt;

    @Column(name = "closed_at")
    private Timestamp closedAt;

    @Column(name = "created_at")
    private Timestamp createdAt;

    @Column(name = "updated_at")
    private Timestamp updatedAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "other_details", length = 1024)
    private String otherDetails;

    // ---- AI classification columns (nullable; populated by async AI client) ----
    @Column(name = "ai_suggested_department", length = 64)
    private String aiSuggestedDepartment;

    @Enumerated(EnumType.STRING)
    @Column(name = "ai_suggested_priority", length = 16)
    private GrievancePriority aiSuggestedPriority;

    @Enumerated(EnumType.STRING)
    @Column(name = "ai_sentiment", length = 16)
    private Sentiment aiSentiment;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    @Column(name = "ai_analyzed_at")
    private Timestamp aiAnalyzedAt;
}

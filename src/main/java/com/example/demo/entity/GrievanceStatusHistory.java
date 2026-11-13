package com.example.demo.entity;

import com.example.demo.entity.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.sql.Timestamp;
import java.util.UUID;

/**
 * Append-only audit record for every grievance status transition.
 * Written by {@code GrievanceServiceImpl.updateStatus(...)} and never deleted or mutated.
 */
@Entity
@Getter
@Setter
@Table(name = "grievance_status_history")
public class GrievanceStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grievance_id", referencedColumnName = "id", nullable = false)
    private GrievanceDetails grievance;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 32)
    private ApplicationStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 32, nullable = false)
    private ApplicationStatus toStatus;

    @Column(columnDefinition = "TEXT")
    private String remarks;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by", referencedColumnName = "id")
    private Users changedBy;

    @Column(name = "changed_at", nullable = false)
    private Timestamp changedAt;
}

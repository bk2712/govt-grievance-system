package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.sql.Timestamp;
import java.util.UUID;

/**
 * Threaded comments on a grievance. {@code isInternal=true} means officer-only visibility
 * (not shown to citizens) — used for internal triage notes.
 */
@Entity
@Getter
@Setter
@Table(name = "grievance_remark")
public class GrievanceRemark {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grievance_id", referencedColumnName = "id", nullable = false)
    private GrievanceDetails grievance;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", referencedColumnName = "id", nullable = false)
    private Users author;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String body;

    @Column(name = "is_internal", nullable = false)
    private boolean isInternal = false;

    @Column(name = "created_at", nullable = false)
    private Timestamp createdAt;
}

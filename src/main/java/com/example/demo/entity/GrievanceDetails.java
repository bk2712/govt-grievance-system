package com.example.demo.entity;

import com.example.demo.entity.enums.ApplicationStatus;
import com.example.demo.entity.enums.GrievancePriority;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;

import java.sql.Timestamp;
import java.util.Objects;
import java.util.UUID;

@Entity
@Data
@Table(name = "user_applications")
public class GrievanceDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Users users;
    @Column(columnDefinition = "TEXT")
    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "department_id")
    private Integer deptId;
    @Enumerated(EnumType.STRING)
    private GrievancePriority priority;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;
    private Integer assignee;
    @Column(name = "sla_hours")
    private Integer slaHours;
    @Column(name = "sla_deadline")
    private Timestamp slaDeadline;
    @Column(name = "created_at")
    private Timestamp createdAt;
    @Column(name = "updated_at")
    private Timestamp updated_at;
    @Column(name = "updated_by")
    private String updatedBy;
    private String otherDetails;
}

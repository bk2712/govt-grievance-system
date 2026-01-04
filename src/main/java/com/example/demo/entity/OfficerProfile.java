package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Data
@Table(name = "officer_profile")
public class OfficerProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Integer id;
    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, referencedColumnName = "id")
    private Users users;
    @Column(name = "department_id")
    private Integer deptId;
    private String designation;
    @Column(name = "is_active")
    private Boolean isActive;
    private Timestamp createdAt;
    @Column(name = "updated_at")
    private Timestamp updated_at;
    @Column(name = "updated_by")
    private String updatedBy;
}

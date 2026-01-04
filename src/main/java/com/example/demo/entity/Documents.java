package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.sql.Timestamp;
import java.util.UUID;

@Data
@Entity
@Table(name = "documents")
public class Documents {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne
    @JoinColumn(name = "user_application_id", nullable = false, referencedColumnName = "id")
    private GrievanceDetails grievanceDetails;
    @Column(name = "uploaded_by")
    private String uploadedBy;
    private String filename;
    @Column(name = "file_type")
    private String fileType;
    @Column(name = "file_url")
    private String fileUrl;
    private Integer size;
    @Column(name = "created_at")
    private Timestamp createdAt;
    @Column(name = "reference_type")
    private String referenceType;
}

package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Data
@Table(name = "email_details")
public class EmailDetails {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @ManyToOne
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private Users user;
    @Column(name = "expire_at")
    private Timestamp expireAt;
    @Column(name = "is_used", columnDefinition = "boolean default false")
    private boolean isUsed;  // agr bnde ne ek brr bhi click kr dia to that means usne verify krwa lia h email
    private String description;
    private String subject;
}

package com.example.demo.entity;

import com.example.demo.entity.enums.OtpType;
import jakarta.persistence.*;
import lombok.Data;

import java.sql.Timestamp;

@Entity
@Data
@Table(name = "otp_details")
public class OtpDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id")
    private Integer id;
    @Column(name = "otp", nullable = false)
    private Integer otp;
    @Column(name = "otp_expiration_time")
    private Timestamp expirationTime;
    @Column(name = "type")
    private OtpType type;
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false, referencedColumnName = "id")
    private Users users;
}

package com.example.demo.entity;

import com.example.demo.entity.enums.PaymentMethod;
import com.example.demo.entity.enums.TransactionStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Time;
import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "transactions")
public class Transactions {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false, referencedColumnName = "id")
    private GrievanceDetails applicationId;
    private double amount;
    @Column(name = "total_amount")
    private double totalAmount;
    @Column(name = "order_no")
    private String orderNo;
    @Enumerated(EnumType.STRING)
    private TransactionStatus status= TransactionStatus.PENDING;
    @Column(name = "created_at")
    private Timestamp createdAt;
    @Column(name = "updated_at")
    private Timestamp updatedAt;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;
}

package com.example.demo.dao;

import com.example.demo.entity.OtpDetails;
import com.example.demo.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OtpDetailsRepo extends JpaRepository<OtpDetails, Integer> {
    OtpDetails findTopByUsersOrderByExpirationTimeDesc(Users user);

    @Query("SELECT otpd FROM OtpDetails otpd WHERE otpd.users.email = :email AND otpd.otp = :otp")
    OtpDetails findByOtpAndEmail(@Param("otp") Integer otp, @Param("email") String email);
}

package com.example.demo.dao;

import com.example.demo.entity.EmailDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface EmailDetailsRepo extends JpaRepository<EmailDetails, Integer> {

    @Query("Select ed from EmailDetails ed where ed.user.id= :userId")
    EmailDetails findByUserId(UUID userId);
}

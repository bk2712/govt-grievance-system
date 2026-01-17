package com.example.demo.dao;

import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.enums.ApplicationStatus;
import jakarta.transaction.Transactional;
import org.hibernate.boot.models.JpaAnnotations;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.JpqlQueryBuilder;
import org.springframework.data.repository.query.Param;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GrievanceDetailsRepo extends JpaRepository<GrievanceDetails, UUID> {
    @Query("SELECT gd from GrievanceDetails gd where gd.users.id= :userId order by gd.createdAt desc")
    List<GrievanceDetails> getApplicationsForUser(@Param("userId") UUID userId);

    @Modifying
    @Transactional
    @Query("UPDATE GrievanceDetails gd set gd.status= :status where gd.id= :id")
    void updateApplicationStatus(@Param("id") UUID id, @Param("status") ApplicationStatus status);
}

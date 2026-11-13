package com.example.demo.dao;

import com.example.demo.entity.OfficerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OfficerProfileRepo extends JpaRepository<OfficerProfile, Integer> {
    Optional<OfficerProfile> findByUser_Id(UUID userId);
    List<OfficerProfile> findByDepartment_IdAndIsActiveTrue(Integer departmentId);
}

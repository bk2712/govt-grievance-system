package com.example.demo.dao;

import com.example.demo.entity.GrievanceRemark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GrievanceRemarkRepo extends JpaRepository<GrievanceRemark, UUID> {
    List<GrievanceRemark> findByGrievance_IdOrderByCreatedAtAsc(UUID grievanceId);
    List<GrievanceRemark> findByGrievance_IdAndIsInternalFalseOrderByCreatedAtAsc(UUID grievanceId);
}

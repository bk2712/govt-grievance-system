package com.example.demo.dao;

import com.example.demo.entity.GrievanceStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GrievanceStatusHistoryRepo extends JpaRepository<GrievanceStatusHistory, UUID> {
    List<GrievanceStatusHistory> findByGrievance_IdOrderByChangedAtAsc(UUID grievanceId);
}

package com.example.demo.dao;

import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.enums.ApplicationStatus;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Repository
public interface GrievanceDetailsRepo
        extends JpaRepository<GrievanceDetails, UUID>, JpaSpecificationExecutor<GrievanceDetails> {

    @Query("SELECT gd FROM GrievanceDetails gd WHERE gd.users.id = :userId ORDER BY gd.createdAt DESC")
    List<GrievanceDetails> getApplicationsForUser(@Param("userId") UUID userId);

    @Query("SELECT gd FROM GrievanceDetails gd WHERE gd.users.id = :userId")
    Page<GrievanceDetails> findByUserId(@Param("userId") UUID userId, Pageable pageable);

    Page<GrievanceDetails> findByAssignedOfficer_Id(UUID officerId, Pageable pageable);

    Page<GrievanceDetails> findByDeptId(Integer deptId, Pageable pageable);

    /** Pool queue: unassigned grievances in a department. */
    Page<GrievanceDetails> findByDeptIdAndAssignedOfficerIsNull(Integer deptId, Pageable pageable);

    long countByStatus(ApplicationStatus status);

    long countByDeptId(Integer deptId);

    @Query("SELECT COUNT(g) FROM GrievanceDetails g WHERE g.createdAt BETWEEN :from AND :to")
    long countBetween(@Param("from") Timestamp from, @Param("to") Timestamp to);

    @Modifying
    @Transactional
    @Query("UPDATE GrievanceDetails gd SET gd.status = :status WHERE gd.id = :id")
    void updateApplicationStatus(@Param("id") UUID id, @Param("status") ApplicationStatus status);

    // ---- Analytics projection queries (used by AnalyticsService) ----
    @Query("""
            SELECT g.status, COUNT(g) FROM GrievanceDetails g
            GROUP BY g.status
            """)
    List<Object[]> countGroupByStatus();

    @Query("""
            SELECT g.priority, COUNT(g) FROM GrievanceDetails g
            WHERE g.priority IS NOT NULL
            GROUP BY g.priority
            """)
    List<Object[]> countGroupByPriority();

    @Query("""
            SELECT g.deptId, COUNT(g) FROM GrievanceDetails g
            WHERE g.deptId IS NOT NULL
            GROUP BY g.deptId
            """)
    List<Object[]> countGroupByDepartment();
}

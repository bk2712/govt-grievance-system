package com.example.demo.dao;

import com.example.demo.entity.Documents;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AttachmentRepo extends JpaRepository<Documents, UUID> {

    List<Documents> findByGrievanceDetails_IdOrderByCreatedAtAsc(UUID grievanceId);
}

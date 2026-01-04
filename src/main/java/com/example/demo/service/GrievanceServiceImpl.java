package com.example.demo.service;

import com.example.demo.dao.GrievanceDetailsRepo;
import com.example.demo.entity.GrievanceDetails;
import com.example.demo.entity.enums.ApplicationStatus;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Service
public class GrievanceServiceImpl implements GrievanceService{

    @Autowired
    GrievanceDetailsRepo grievanceDetailsRepo;

    @Autowired
    CloudinaryServiceImpl cloudinaryService;

    @Override
    @Transactional
    public ResponseEntity<?> submitGrievance(GrievanceDetails grievanceDetails, List<MultipartFile> documents) {
        saveApplicationDetail(grievanceDetails);
        for(MultipartFile doc: documents){
            cloudinaryService.uploadAndSaveFile(grievanceDetails, doc);
        }
        return ResponseEntity.ok("Application has been submitted successfully!");
    }

    @Override
    public List<GrievanceDetails> getAllApplications(String userId) {
        return grievanceDetailsRepo.getApplicationsForUser(UUID.fromString(userId));
    }

    public void saveApplicationDetail(GrievanceDetails grievanceDetails){
        grievanceDetails.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        grievanceDetails.setStatus(ApplicationStatus.PAYMENT_PENDING);
        grievanceDetailsRepo.save(grievanceDetails);
    }
}

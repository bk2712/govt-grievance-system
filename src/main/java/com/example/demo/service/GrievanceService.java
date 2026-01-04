package com.example.demo.service;

import com.example.demo.entity.GrievanceDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface GrievanceService {
    ResponseEntity<?> submitGrievance(GrievanceDetails grievanceDetails, List<MultipartFile> documents);

    List<GrievanceDetails> getAllApplications(String userId);
}

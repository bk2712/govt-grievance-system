package com.example.demo.controller;

import com.example.demo.entity.GrievanceDetails;
import com.example.demo.service.GrievanceService;
import com.example.demo.service.GrievanceServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/grievance")
public class GrievanceController {

    @Autowired
    GrievanceService grievanceService;

    private static final Logger LOG = LoggerFactory.getLogger(GrievanceController.class);

    @PostMapping("/submit")
    ResponseEntity<?> submitGrievance(@RequestPart GrievanceDetails grievanceDetails, @RequestPart List<MultipartFile> documents){
        LOG.info("******* Grienvance Details: {}", grievanceDetails);
        return grievanceService.submitGrievance(grievanceDetails, documents);
    }

    @GetMapping("/getAllApplications")
    List<GrievanceDetails> getAllApplications(@RequestParam String userId){
        return grievanceService.getAllApplications(userId);
    }
}

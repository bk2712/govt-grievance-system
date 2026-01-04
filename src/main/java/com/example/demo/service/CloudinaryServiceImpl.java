package com.example.demo.service;

import com.example.demo.dao.AttachmentRepo;
import com.example.demo.entity.Documents;
import com.example.demo.entity.GrievanceDetails;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.cloudinary.Cloudinary;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class CloudinaryServiceImpl {

    @Autowired
    AttachmentRepo attachmentRepo;

    private final Cloudinary cloudinary;

    public CloudinaryServiceImpl(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public void uploadAndSaveFile(GrievanceDetails grievanceDetails, MultipartFile file){
        Map<String, Object> uploadedDocDets = uploadFile(file);
        Documents attachment = new Documents();
        attachment.setGrievanceDetails(grievanceDetails);
        attachment.setUploadedBy(String.valueOf(grievanceDetails.getUsers().getId()));
        attachment.setFilename(file.getOriginalFilename());
        attachment.setFileType(file.getContentType());
        attachment.setFileUrl(uploadedDocDets.get("secure_url").toString());
        attachment.setSize((int) file.getSize());
        attachment.setCreatedAt(Timestamp.valueOf(LocalDateTime.now()));

        attachmentRepo.save(attachment);

    }
    public Map uploadFile(MultipartFile file) {
        try {

            String originalName = FilenameUtils.getBaseName(file.getOriginalFilename());
            String extension = FilenameUtils.getExtension(file.getOriginalFilename());

            Map<String, Object> options = new HashMap<>();
            options.put("folder", "grievance_attachments");
            options.put("public_id", originalName.replaceAll("[^a-zA-Z0-9-_]", "_"));

            // Determine resource type
            if (extension.equalsIgnoreCase("pdf") ||
                    extension.equalsIgnoreCase("docx") ||
                    extension.equalsIgnoreCase("xlsx")) {
                options.put("resource_type", "raw"); // for documents
            } else {
                options.put("resource_type", "image"); // for images
            }

            // Upload to Cloudinary
            Map<String, Object> uploadResult = cloudinary.uploader().upload(file.getBytes(), options);

            // Ensure URL ends with proper extension for raw files
            String url = uploadResult.get("secure_url").toString();
            if (options.get("resource_type").equals("raw") && !url.endsWith("." + extension)) {
                url = url + "." + extension;
                uploadResult.put("secure_url", url);
            }

            return uploadResult;

        } catch (IOException e) {
            throw new RuntimeException("File upload failed", e);
        }
    }
}

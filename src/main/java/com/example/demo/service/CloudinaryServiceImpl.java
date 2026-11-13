package com.example.demo.service;

import com.cloudinary.Cloudinary;
import com.example.demo.dao.AttachmentRepo;
import com.example.demo.entity.Documents;
import com.example.demo.entity.GrievanceDetails;
import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class CloudinaryServiceImpl {

    private static final Logger LOG = LoggerFactory.getLogger(CloudinaryServiceImpl.class);

    private final AttachmentRepo attachmentRepo;
    private final Cloudinary cloudinary;

    public CloudinaryServiceImpl(Cloudinary cloudinary, AttachmentRepo attachmentRepo) {
        this.cloudinary = cloudinary;
        this.attachmentRepo = attachmentRepo;
    }

    /**
     * Uploads a file to Cloudinary and persists a Documents row.
     * Returns the public URL so callers (e.g. GrievanceService) can forward it to the AI service.
     */
    public String uploadAndSaveFile(GrievanceDetails grievanceDetails, MultipartFile file) {
        Map<String, Object> uploaded = uploadFile(file);
        String url = uploaded.get("secure_url").toString();

        Documents attachment = new Documents();
        attachment.setGrievanceDetails(grievanceDetails);
        attachment.setUploadedBy(String.valueOf(grievanceDetails.getUsers().getId()));
        attachment.setFilename(file.getOriginalFilename());
        attachment.setFileType(file.getContentType());
        attachment.setFileUrl(url);
        attachment.setSize((int) file.getSize());
        attachment.setCreatedAt(Timestamp.valueOf(LocalDateTime.now()));
        attachmentRepo.save(attachment);
        return url;
    }

    public Map<String, Object> uploadFile(MultipartFile file) {
        try {
            String originalName = FilenameUtils.getBaseName(file.getOriginalFilename());
            String extension = FilenameUtils.getExtension(file.getOriginalFilename());

            Map<String, Object> options = new HashMap<>();
            options.put("folder", "grievance_attachments");
            options.put("public_id", originalName.replaceAll("[^a-zA-Z0-9-_]", "_"));

            // WHY: Cloudinary treats PDFs/office docs as "raw" (binary) and images as "image".
            if (extension.equalsIgnoreCase("pdf")
                    || extension.equalsIgnoreCase("docx")
                    || extension.equalsIgnoreCase("xlsx")) {
                options.put("resource_type", "raw");
            } else {
                options.put("resource_type", "image");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> uploadResult = cloudinary.uploader().upload(file.getBytes(), options);
            String url = uploadResult.get("secure_url").toString();
            if ("raw".equals(options.get("resource_type")) && !url.endsWith("." + extension)) {
                uploadResult.put("secure_url", url + "." + extension);
            }
            return uploadResult;
        } catch (IOException e) {
            LOG.error("Cloudinary upload failed: {}", e.getMessage(), e);
            throw new RuntimeException("File upload failed", e);
        }
    }
}

package com.example.demo.dto.grievance;

import java.sql.Timestamp;
import java.util.UUID;

/** File attached to a grievance (stored in Cloudinary). */
public record AttachmentResponse(
        UUID id,
        String filename,
        String fileType,
        String fileUrl,
        Integer size,
        Timestamp createdAt
) {}

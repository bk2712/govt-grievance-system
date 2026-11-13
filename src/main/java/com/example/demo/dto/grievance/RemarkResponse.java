package com.example.demo.dto.grievance;

import java.sql.Timestamp;
import java.util.UUID;

public record RemarkResponse(
        UUID id,
        UUID authorId,
        String authorName,
        String body,
        boolean internal,
        Timestamp createdAt
) {}

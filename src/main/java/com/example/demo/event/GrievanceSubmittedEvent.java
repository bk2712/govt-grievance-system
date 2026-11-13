package com.example.demo.event;

import java.util.UUID;

public record GrievanceSubmittedEvent(UUID grievanceId, UUID submittedByUserId, Integer departmentId) {}

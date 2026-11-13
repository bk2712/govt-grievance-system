package com.example.demo.event;

import java.util.UUID;

public record OfficerAssignedEvent(UUID grievanceId, UUID officerUserId, UUID assignedByUserId) {}

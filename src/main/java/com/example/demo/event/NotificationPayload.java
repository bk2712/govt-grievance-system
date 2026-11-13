package com.example.demo.event;

import java.time.Instant;
import java.util.UUID;

/** Wire format sent over WebSocket to the frontend. */
public record NotificationPayload(
        String type,          // GRIEVANCE_SUBMITTED | STATUS_CHANGED | OFFICER_ASSIGNED
        UUID grievanceId,
        String title,
        String message,
        Instant timestamp
) {
    public static NotificationPayload now(String type, UUID grievanceId, String title, String message) {
        return new NotificationPayload(type, grievanceId, title, message, Instant.now());
    }
}

package com.example.demo.event;

import com.example.demo.dao.DepartmentRepo;
import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.entity.Department;
import com.example.demo.entity.Users;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Pushes WebSocket notifications in response to grievance lifecycle events.
 *
 * {@link TransactionalEventListener} with {@code AFTER_COMMIT} guarantees we never notify
 * about a change that was later rolled back. {@code @Async} keeps the originating request thread fast.
 */
@Component
public class GrievanceEventListener {

    private static final Logger LOG = LoggerFactory.getLogger(GrievanceEventListener.class);

    private final SimpMessagingTemplate messaging;
    private final DepartmentRepo departmentRepo;
    private final UserRegLoginRepo userRepo;

    public GrievanceEventListener(SimpMessagingTemplate messaging,
                                  DepartmentRepo departmentRepo,
                                  UserRegLoginRepo userRepo) {
        this.messaging = messaging;
        this.departmentRepo = departmentRepo;
        this.userRepo = userRepo;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(GrievanceSubmittedEvent event) {
        LOG.info("Broadcast: grievance submitted {} dept={}", event.grievanceId(), event.departmentId());

        // Notify officers in the department
        if (event.departmentId() != null) {
            departmentRepo.findById(event.departmentId()).ifPresent(dept -> {
                String destination = "/topic/officers/" + dept.getCode();
                messaging.convertAndSend(destination,
                        NotificationPayload.now("GRIEVANCE_SUBMITTED",
                                event.grievanceId(),
                                "New grievance",
                                "A new grievance has been submitted to your department."));
            });
        }

        // Confirmation to the citizen
        notifyUser(event.submittedByUserId(), NotificationPayload.now(
                "GRIEVANCE_SUBMITTED",
                event.grievanceId(),
                "Grievance received",
                "Your grievance has been received and is under review."));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(GrievanceStatusChangedEvent event) {
        LOG.info("Broadcast: status changed {} {} -> {}", event.grievanceId(), event.fromStatus(), event.toStatus());

        String message = "Status changed from " + event.fromStatus() + " to " + event.toStatus();
        notifyUser(event.citizenUserId(), NotificationPayload.now(
                "STATUS_CHANGED",
                event.grievanceId(),
                "Grievance update",
                message));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOfficerAssigned(OfficerAssignedEvent event) {
        notifyUser(event.officerUserId(), NotificationPayload.now(
                "OFFICER_ASSIGNED",
                event.grievanceId(),
                "New assignment",
                "You have been assigned a grievance."));
    }

    private void notifyUser(java.util.UUID userId, NotificationPayload payload) {
        if (userId == null) return;
        // Lookup the user's email which is the STOMP principal name
        Users user = userRepo.findById(userId).orElse(null);
        if (user == null) return;
        messaging.convertAndSendToUser(user.getEmail(), "/queue/notifications", payload);
    }
}

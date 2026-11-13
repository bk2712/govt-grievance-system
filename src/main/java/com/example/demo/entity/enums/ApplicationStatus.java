package com.example.demo.entity.enums;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Lifecycle states for a grievance. State transitions are validated by
 * {@link #canTransitionTo(ApplicationStatus)} — see V3 Flyway migration for the DB CHECK.
 */
public enum ApplicationStatus {
    DRAFT,
    PAYMENT_PENDING,
    SUBMITTED,
    UNDER_REVIEW,
    ASSIGNED,
    IN_PROGRESS,
    RESOLVED,
    REJECTED,
    REOPENED,
    ESCALATED,
    CLOSED;

    // WHY: Map.of() caps at 10 entries — we have 11 states, so Map.ofEntries + Map.entry.
    private static final Map<ApplicationStatus, Set<ApplicationStatus>> TRANSITIONS = Map.ofEntries(
            Map.entry(DRAFT,           EnumSet.of(PAYMENT_PENDING, SUBMITTED)),
            Map.entry(PAYMENT_PENDING, EnumSet.of(SUBMITTED, DRAFT)),
            // WHY: allow SUBMITTED → ASSIGNED so admin can assign directly without an intermediate
            // UNDER_REVIEW step. Government workflows often do initial triage + assignment in one action.
            Map.entry(SUBMITTED,       EnumSet.of(UNDER_REVIEW, ASSIGNED, REJECTED)),
            Map.entry(UNDER_REVIEW,    EnumSet.of(ASSIGNED, REJECTED)),
            Map.entry(ASSIGNED,        EnumSet.of(IN_PROGRESS, REJECTED, ESCALATED)),
            Map.entry(IN_PROGRESS,     EnumSet.of(RESOLVED, ESCALATED, REJECTED)),
            Map.entry(RESOLVED,        EnumSet.of(CLOSED, REOPENED)),
            Map.entry(REJECTED,        EnumSet.of(REOPENED, CLOSED)),
            Map.entry(REOPENED,        EnumSet.of(UNDER_REVIEW, ASSIGNED, IN_PROGRESS)),
            Map.entry(ESCALATED,       EnumSet.of(IN_PROGRESS, RESOLVED, REJECTED)),
            Map.entry(CLOSED,          EnumSet.noneOf(ApplicationStatus.class))
    );

    public boolean canTransitionTo(ApplicationStatus next) {
        return TRANSITIONS.getOrDefault(this, EnumSet.noneOf(ApplicationStatus.class)).contains(next);
    }

    public boolean isTerminal() {
        return this == CLOSED;
    }

    public boolean isOpen() {
        return this != CLOSED && this != RESOLVED && this != REJECTED;
    }
}

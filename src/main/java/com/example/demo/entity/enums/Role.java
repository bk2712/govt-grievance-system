package com.example.demo.entity.enums;

/**
 * Access roles. The Spring Security authority is {@code "ROLE_" + name()} —
 * e.g. {@link #OFFICER} becomes {@code ROLE_OFFICER}.
 *
 * <ul>
 *   <li>{@link #CITIZEN} — default on signup; can submit and track own grievances.</li>
 *   <li>{@link #OFFICER} — triages grievances for their department.</li>
 *   <li>{@link #ADMIN}   — manages users, departments, views system analytics.</li>
 * </ul>
 */
public enum Role {
    CITIZEN,
    OFFICER,
    ADMIN
}

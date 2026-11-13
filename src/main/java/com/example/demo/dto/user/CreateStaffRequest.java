package com.example.demo.dto.user;

import com.example.demo.entity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Admin-only payload to provision a staff user (OFFICER or ADMIN) directly, bypassing
 * the public self-signup + email-verification flow.
 *
 * WHY: real government portals don't let staff self-register — the admin provisions
 * accounts and distributes credentials out-of-band. The user is enabled on creation.
 */
public record CreateStaffRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(max = 100) String firstname,
        @NotBlank @Size(max = 100) String lastname,
        @Pattern(regexp = "^$|^[+0-9 ()-]{7,20}$") String phone,
        @NotNull Role role,
        Integer departmentId,            // required when role=OFFICER
        @Size(max = 100) String designation,
        // WHY: 8+ chars + upper + lower + digit + special — same policy as citizen signup.
        @NotBlank
        @Size(min = 8, max = 72)
        @Pattern(regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$",
                message = "Password must contain uppercase, lowercase, digit, and special character")
        String temporaryPassword
) {}

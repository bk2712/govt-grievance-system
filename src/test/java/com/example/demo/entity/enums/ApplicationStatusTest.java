package com.example.demo.entity.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** State-machine invariants that the grievance lifecycle depends on. */
class ApplicationStatusTest {

    @ParameterizedTest(name = "{0} -> {1} is allowed={2}")
    @CsvSource({
            "DRAFT,PAYMENT_PENDING,true",
            "DRAFT,SUBMITTED,true",
            "SUBMITTED,UNDER_REVIEW,true",
            "SUBMITTED,REJECTED,true",
            "UNDER_REVIEW,ASSIGNED,true",
            "ASSIGNED,IN_PROGRESS,true",
            "IN_PROGRESS,RESOLVED,true",
            "RESOLVED,CLOSED,true",
            "RESOLVED,REOPENED,true",
            "DRAFT,RESOLVED,false",
            "CLOSED,IN_PROGRESS,false",
            "SUBMITTED,CLOSED,false",
            "ASSIGNED,CLOSED,false"
    })
    void transitionAllowedness(ApplicationStatus from, ApplicationStatus to, boolean expected) {
        assertThat(from.canTransitionTo(to)).isEqualTo(expected);
    }

    @Test
    @DisplayName("CLOSED has no onward transitions")
    void closedIsTerminal() {
        assertThat(ApplicationStatus.CLOSED.isTerminal()).isTrue();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            assertThat(ApplicationStatus.CLOSED.canTransitionTo(s)).isFalse();
        }
    }

    @Test
    @DisplayName("isOpen is false for terminal statuses")
    void openStatuses() {
        assertThat(ApplicationStatus.SUBMITTED.isOpen()).isTrue();
        assertThat(ApplicationStatus.IN_PROGRESS.isOpen()).isTrue();
        assertThat(ApplicationStatus.RESOLVED.isOpen()).isFalse();
        assertThat(ApplicationStatus.CLOSED.isOpen()).isFalse();
        assertThat(ApplicationStatus.REJECTED.isOpen()).isFalse();
    }
}

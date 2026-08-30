package com.jobpilot.service.workflow;

import com.jobpilot.exception.InvalidStateTransitionException;
import com.jobpilot.model.enums.ApplicationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationStateMachineTest {

    private ApplicationStateMachine stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = new ApplicationStateMachine();
    }

    @ParameterizedTest(name = "Valid transition from {0} to {1}")
    @CsvSource({
            "WISHLIST, APPLIED",
            "WISHLIST, WITHDRAWN",
            "APPLIED, SCREENING",
            "APPLIED, INTERVIEWING",
            "APPLIED, REJECTED",
            "APPLIED, WITHDRAWN",
            "SCREENING, INTERVIEWING",
            "SCREENING, REJECTED",
            "SCREENING, WITHDRAWN",
            "INTERVIEWING, OFFER",
            "INTERVIEWING, REJECTED",
            "INTERVIEWING, WITHDRAWN",
            "OFFER, ACCEPTED",
            "OFFER, REJECTED",
            "OFFER, WITHDRAWN"
    })
    @DisplayName("Should permit valid forward state transitions")
    void shouldPermitValidTransitions(ApplicationStatus from, ApplicationStatus to) {
        assertThat(stateMachine.isValidTransition(from, to)).isTrue();
        assertThatCode(() -> stateMachine.validateTransition(from, to)).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "Invalid transition from {0} to {1}")
    @CsvSource({
            "WISHLIST, SCREENING",
            "WISHLIST, INTERVIEWING",
            "WISHLIST, OFFER",
            "WISHLIST, ACCEPTED",
            "WISHLIST, REJECTED",
            "APPLIED, WISHLIST",
            "APPLIED, OFFER",
            "APPLIED, ACCEPTED",
            "SCREENING, WISHLIST",
            "SCREENING, APPLIED",
            "SCREENING, OFFER",
            "SCREENING, ACCEPTED",
            "INTERVIEWING, WISHLIST",
            "INTERVIEWING, APPLIED",
            "INTERVIEWING, SCREENING",
            "INTERVIEWING, ACCEPTED",
            "OFFER, WISHLIST",
            "OFFER, APPLIED",
            "OFFER, SCREENING",
            "OFFER, INTERVIEWING",
            "ACCEPTED, WISHLIST",
            "ACCEPTED, APPLIED",
            "ACCEPTED, SCREENING",
            "ACCEPTED, INTERVIEWING",
            "ACCEPTED, OFFER",
            "ACCEPTED, REJECTED",
            "ACCEPTED, WITHDRAWN",
            "REJECTED, WISHLIST",
            "REJECTED, APPLIED",
            "REJECTED, SCREENING",
            "REJECTED, INTERVIEWING",
            "REJECTED, OFFER",
            "REJECTED, ACCEPTED",
            "REJECTED, WITHDRAWN",
            "WITHDRAWN, WISHLIST",
            "WITHDRAWN, APPLIED",
            "WITHDRAWN, SCREENING",
            "WITHDRAWN, INTERVIEWING",
            "WITHDRAWN, OFFER",
            "WITHDRAWN, ACCEPTED",
            "WITHDRAWN, REJECTED"
    })
    @DisplayName("Should reject invalid state transitions")
    void shouldRejectInvalidTransitions(ApplicationStatus from, ApplicationStatus to) {
        assertThat(stateMachine.isValidTransition(from, to)).isFalse();
        assertThatThrownBy(() -> stateMachine.validateTransition(from, to))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("Invalid status transition from");
    }

    @Test
    @DisplayName("Should allow same-status updates for idempotent audit logging")
    void shouldAllowSameStatusUpdates() {
        for (ApplicationStatus status : ApplicationStatus.values()) {
            assertThat(stateMachine.isValidTransition(status, status)).isTrue();
            assertThatCode(() -> stateMachine.validateTransition(status, status)).doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("Should return false for null transitions")
    void shouldReturnFalseForNullTransitions() {
        assertThat(stateMachine.isValidTransition(null, ApplicationStatus.APPLIED)).isFalse();
        assertThat(stateMachine.isValidTransition(ApplicationStatus.WISHLIST, null)).isFalse();
        assertThat(stateMachine.isValidTransition(null, null)).isFalse();
    }
}

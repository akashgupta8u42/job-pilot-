package com.jobpilot.service.workflow;

import com.jobpilot.exception.InvalidStateTransitionException;
import com.jobpilot.model.enums.ApplicationStatus;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class ApplicationStateMachine {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> VALID_TRANSITIONS = new EnumMap<>(ApplicationStatus.class);

    static {
        // WISHLIST -> APPLIED, WITHDRAWN
        VALID_TRANSITIONS.put(ApplicationStatus.WISHLIST, EnumSet.of(
                ApplicationStatus.APPLIED,
                ApplicationStatus.WITHDRAWN
        ));

        // APPLIED -> SCREENING, INTERVIEWING, REJECTED, WITHDRAWN
        VALID_TRANSITIONS.put(ApplicationStatus.APPLIED, EnumSet.of(
                ApplicationStatus.SCREENING,
                ApplicationStatus.INTERVIEWING,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));

        // SCREENING -> INTERVIEWING, REJECTED, WITHDRAWN
        VALID_TRANSITIONS.put(ApplicationStatus.SCREENING, EnumSet.of(
                ApplicationStatus.INTERVIEWING,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));

        // INTERVIEWING -> OFFER, REJECTED, WITHDRAWN
        VALID_TRANSITIONS.put(ApplicationStatus.INTERVIEWING, EnumSet.of(
                ApplicationStatus.OFFER,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));

        // OFFER -> ACCEPTED, REJECTED, WITHDRAWN
        VALID_TRANSITIONS.put(ApplicationStatus.OFFER, EnumSet.of(
                ApplicationStatus.ACCEPTED,
                ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN
        ));

        // ACCEPTED -> Terminal
        VALID_TRANSITIONS.put(ApplicationStatus.ACCEPTED, Collections.emptySet());

        // REJECTED -> Terminal
        VALID_TRANSITIONS.put(ApplicationStatus.REJECTED, Collections.emptySet());

        // WITHDRAWN -> Terminal
        VALID_TRANSITIONS.put(ApplicationStatus.WITHDRAWN, Collections.emptySet());
    }

    public boolean isValidTransition(ApplicationStatus from, ApplicationStatus to) {
        if (from == null || to == null) {
            return false;
        }
        if (from == to) {
            return true; // same-status is allowed as an idempotent audit note update
        }
        Set<ApplicationStatus> allowed = VALID_TRANSITIONS.get(from);
        return allowed != null && allowed.contains(to);
    }

    public void validateTransition(ApplicationStatus from, ApplicationStatus to) {
        if (!isValidTransition(from, to)) {
            Set<ApplicationStatus> allowed = VALID_TRANSITIONS.getOrDefault(from, Collections.emptySet());
            throw new InvalidStateTransitionException(
                    String.format("Invalid status transition from %s to %s. Allowed target states: %s",
                            from, to, allowed.isEmpty() ? "none (terminal state)" : allowed)
            );
        }
    }

    public Set<ApplicationStatus> getAllowedNextStates(ApplicationStatus current) {
        if (current == null) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(VALID_TRANSITIONS.getOrDefault(current, Collections.emptySet()));
    }
}

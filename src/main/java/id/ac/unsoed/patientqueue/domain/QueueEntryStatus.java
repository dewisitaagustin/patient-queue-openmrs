package id.ac.unsoed.patientqueue.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Status antrian beserta aturan perpindahannya (state machine):
 *
 * <pre>
 *   WAITING --> CALLED --> DONE
 *      |           |
 *      +-----------+--> CANCELLED
 * </pre>
 */
public enum QueueEntryStatus {
    WAITING,
    CALLED,
    DONE,
    CANCELLED;

    /** Status tujuan yang boleh dicapai dari status ini. */
    public Set<QueueEntryStatus> allowedNextStatuses() {
        return switch (this) {
            case WAITING -> EnumSet.of(CALLED, CANCELLED);
            case CALLED -> EnumSet.of(DONE, CANCELLED);
            case DONE, CANCELLED -> EnumSet.noneOf(QueueEntryStatus.class);
        };
    }

    public boolean canTransitionTo(QueueEntryStatus target) {
        return allowedNextStatuses().contains(target);
    }
}

package id.ac.unsoed.patientqueue.exception;

import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(QueueEntryStatus from, QueueEntryStatus to) {
        super("Status tidak bisa diubah dari " + from + " ke " + to);
    }
}

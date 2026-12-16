package id.ac.unsoed.patientqueue.exception;

public class QueueEntryNotFoundException extends RuntimeException {

    public QueueEntryNotFoundException(Long id) {
        super("Antrian dengan id " + id + " tidak ditemukan");
    }
}

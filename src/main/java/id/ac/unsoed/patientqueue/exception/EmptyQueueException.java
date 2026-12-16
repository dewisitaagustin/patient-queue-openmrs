package id.ac.unsoed.patientqueue.exception;

public class EmptyQueueException extends RuntimeException {

    public EmptyQueueException(String servicePoint) {
        super("Tidak ada pasien yang menunggu di " + servicePoint);
    }
}

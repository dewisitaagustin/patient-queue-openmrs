package id.ac.unsoed.patientqueue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Titik masuk aplikasi Patient Queue.
 * Jalankan dengan: docker compose up -d
 */
@SpringBootApplication
public class PatientQueueApplication {

    public static void main(String[] args) {
        SpringApplication.run(PatientQueueApplication.class, args);
    }
}

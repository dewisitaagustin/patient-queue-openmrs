package id.ac.unsoed.patientqueue.repository;

import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Lapisan akses data (setara DAO di OpenMRS, mis. HibernatePatientDAO).
 * Spring Data membuat implementasinya otomatis dari nama method.
 */
public interface QueueEntryRepository extends JpaRepository<QueueEntry, Long> {

    /** Pasien dengan status tertentu di satu poli, urut dari yang paling dulu datang. */
    List<QueueEntry> findByServicePointAndStatusOrderByCreatedAtAsc(String servicePoint, QueueEntryStatus status);

    List<QueueEntry> findByServicePointOrderByCreatedAtAsc(String servicePoint);

    List<QueueEntry> findByStatusOrderByCreatedAtAsc(QueueEntryStatus status);

    List<QueueEntry> findAllByOrderByCreatedAtAsc();

    long countByServicePoint(String servicePoint);
}

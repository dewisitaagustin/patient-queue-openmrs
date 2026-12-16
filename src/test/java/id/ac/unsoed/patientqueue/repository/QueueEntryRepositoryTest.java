package id.ac.unsoed.patientqueue.repository;

import id.ac.unsoed.patientqueue.domain.PriorityLevel;
import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test repository memakai database H2 di memori (bukan MySQL),
 * jadi bisa jalan di GitHub Actions tanpa menyalakan MySQL.
 */
@DataJpaTest
class QueueEntryRepositoryTest {

    @Autowired
    private QueueEntryRepository repository;

    private QueueEntry save(String poli, QueueEntryStatus status, int minutesAgo) {
        QueueEntry e = new QueueEntry();
        e.setPatientUuid("uuid-" + minutesAgo);
        e.setPatientName("Pasien " + minutesAgo);
        e.setServicePoint(poli);
        e.setPriority(PriorityLevel.NORMAL);
        e.setStatus(status);
        e.setQueueNumber(1);
        e.setCreatedAt(LocalDateTime.now().minusMinutes(minutesAgo));
        return repository.save(e);
    }

    @Test
    void findWaitingByServicePoint_returnsOnlyMatching_inArrivalOrder() {
        save("POLI_UMUM", QueueEntryStatus.WAITING, 5);
        save("POLI_UMUM", QueueEntryStatus.WAITING, 30);
        save("POLI_UMUM", QueueEntryStatus.DONE, 60);
        save("POLI_GIGI", QueueEntryStatus.WAITING, 40);

        List<QueueEntry> result = repository
                .findByServicePointAndStatusOrderByCreatedAtAsc("POLI_UMUM", QueueEntryStatus.WAITING);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getPatientName()).isEqualTo("Pasien 30");
        assertThat(result.get(1).getPatientName()).isEqualTo("Pasien 5");
    }

    @Test
    void countByServicePoint_countsAllStatuses() {
        save("POLI_UMUM", QueueEntryStatus.WAITING, 1);
        save("POLI_UMUM", QueueEntryStatus.DONE, 2);
        save("POLI_GIGI", QueueEntryStatus.WAITING, 3);

        assertThat(repository.countByServicePoint("POLI_UMUM")).isEqualTo(2);
    }
}

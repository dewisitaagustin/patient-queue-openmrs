package id.ac.unsoed.patientqueue.service;

import id.ac.unsoed.patientqueue.domain.PriorityLevel;
import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;
import id.ac.unsoed.patientqueue.exception.EmptyQueueException;
import id.ac.unsoed.patientqueue.exception.InvalidStatusTransitionException;
import id.ac.unsoed.patientqueue.exception.QueueEntryNotFoundException;
import id.ac.unsoed.patientqueue.repository.QueueEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test untuk QueueService. Repository di-"mock" dengan Mockito,
 * jadi test ini tidak butuh database sama sekali.
 */
@ExtendWith(MockitoExtension.class)
class QueueServiceTest {

    private static final String POLI = "POLI_UMUM";

    @Mock
    private QueueEntryRepository repository;

    private QueueService service;

    @BeforeEach
    void setUp() {
        service = new QueueService(repository);
    }

    private QueueEntry entry(long id, PriorityLevel priority, QueueEntryStatus status, int minutesAgo) {
        QueueEntry e = new QueueEntry();
        e.setId(id);
        e.setPatientUuid("uuid-" + id);
        e.setPatientName("Pasien " + id);
        e.setServicePoint(POLI);
        e.setPriority(priority);
        e.setStatus(status);
        e.setQueueNumber((int) id);
        e.setCreatedAt(LocalDateTime.now().minusMinutes(minutesAgo));
        return e;
    }

    private void givenWaiting(QueueEntry... entries) {
        when(repository.findByServicePointAndStatusOrderByCreatedAtAsc(POLI, QueueEntryStatus.WAITING))
                .thenReturn(List.of(entries));
        when(repository.save(any(QueueEntry.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Daftar pasien: dapat nomor antrian berikutnya dan status WAITING")
    void registerPatient_assignsNextQueueNumberAndWaitingStatus() {
        when(repository.countByServicePoint(POLI)).thenReturn(4L);
        when(repository.save(any(QueueEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        QueueEntry result = service.registerPatient("uuid-1", "Budi", POLI, null);

        assertThat(result.getQueueNumber()).isEqualTo(999);
        assertThat(result.getStatus()).isEqualTo(QueueEntryStatus.WAITING);
        assertThat(result.getPriority()).isEqualTo(PriorityLevel.NORMAL);
        assertThat(result.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Panggil berikutnya: pasien EMERGENCY didahulukan walau datang belakangan")
    void callNext_prioritizesEmergency() {
        QueueEntry normal = entry(1, PriorityLevel.NORMAL, QueueEntryStatus.WAITING, 30);
        QueueEntry elderly = entry(2, PriorityLevel.ELDERLY, QueueEntryStatus.WAITING, 20);
        QueueEntry emergency = entry(3, PriorityLevel.EMERGENCY, QueueEntryStatus.WAITING, 1);
        givenWaiting(normal, elderly, emergency);

        QueueEntry called = service.callNextPatient(POLI);

        assertThat(called.getId()).isEqualTo(3L);
        assertThat(called.getStatus()).isEqualTo(QueueEntryStatus.CALLED);
        assertThat(called.getCalledAt()).isNotNull();
    }

    @Test
    @DisplayName("Panggil berikutnya: pasien ELDERLY didahulukan dari NORMAL")
    void callNext_prioritizesElderlyOverNormal() {
        QueueEntry normal = entry(1, PriorityLevel.NORMAL, QueueEntryStatus.WAITING, 30);
        QueueEntry elderly = entry(2, PriorityLevel.ELDERLY, QueueEntryStatus.WAITING, 5);
        givenWaiting(normal, elderly);

        assertThat(service.callNextPatient(POLI).getId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Panggil berikutnya: prioritas sama -> yang datang lebih dulu (FIFO)")
    void callNext_fifoWithinSamePriority() {
        QueueEntry first = entry(1, PriorityLevel.NORMAL, QueueEntryStatus.WAITING, 30);
        QueueEntry second = entry(2, PriorityLevel.NORMAL, QueueEntryStatus.WAITING, 10);
        givenWaiting(first, second);

        assertThat(service.callNextPatient(POLI).getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Panggil berikutnya: antrian kosong -> EmptyQueueException")
    void callNext_emptyQueue_throws() {
        when(repository.findByServicePointAndStatusOrderByCreatedAtAsc(POLI, QueueEntryStatus.WAITING))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.callNextPatient(POLI))
                .isInstanceOf(EmptyQueueException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Ubah status: CALLED -> DONE diizinkan")
    void updateStatus_validTransition() {
        QueueEntry called = entry(1, PriorityLevel.NORMAL, QueueEntryStatus.CALLED, 10);
        when(repository.findById(1L)).thenReturn(Optional.of(called));
        when(repository.save(any(QueueEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        QueueEntry result = service.updateStatus(1L, QueueEntryStatus.DONE);

        assertThat(result.getStatus()).isEqualTo(QueueEntryStatus.DONE);
    }

    @Test
    @DisplayName("Ubah status: DONE -> WAITING ditolak")
    void updateStatus_invalidTransition_throws() {
        QueueEntry done = entry(1, PriorityLevel.NORMAL, QueueEntryStatus.DONE, 10);
        when(repository.findById(1L)).thenReturn(Optional.of(done));

        assertThatThrownBy(() -> service.updateStatus(1L, QueueEntryStatus.WAITING))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    @DisplayName("Cari by id: tidak ada -> QueueEntryNotFoundException")
    void getById_notFound_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(QueueEntryNotFoundException.class)
                .hasMessageContaining("99");
    }
}

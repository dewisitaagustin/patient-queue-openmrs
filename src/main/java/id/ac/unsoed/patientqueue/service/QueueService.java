package id.ac.unsoed.patientqueue.service;

import id.ac.unsoed.patientqueue.domain.PriorityLevel;
import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;
import id.ac.unsoed.patientqueue.exception.EmptyQueueException;
import id.ac.unsoed.patientqueue.exception.InvalidStatusTransitionException;
import id.ac.unsoed.patientqueue.exception.QueueEntryNotFoundException;
import id.ac.unsoed.patientqueue.repository.QueueEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Logika bisnis antrian pasien (setara PatientServiceImpl di OpenMRS).
 */
@Service
@Transactional
public class QueueService {

    private final QueueEntryRepository repository;

    public QueueService(QueueEntryRepository repository) {
        this.repository = repository;
    }

    public QueueEntry registerPatient(String patientUuid, String patientName,
                                      String servicePoint, PriorityLevel priority) {
        QueueEntry entry = new QueueEntry();
        entry.setPatientUuid(patientUuid);
        entry.setPatientName(patientName);
        entry.setServicePoint(servicePoint);
        entry.setPriority(priority == null ? PriorityLevel.NORMAL : priority);
        entry.setStatus(QueueEntryStatus.WAITING);
        entry.setCreatedAt(LocalDateTime.now());
        entry.setQueueNumber((int) repository.countByServicePoint(servicePoint) + 1);
        return repository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<QueueEntry> findEntries(QueueEntryStatus status, String servicePoint) {
        if (status != null && servicePoint != null) {
            return repository.findByServicePointAndStatusOrderByCreatedAtAsc(servicePoint, status);
        }
        if (servicePoint != null) {
            return repository.findByServicePointOrderByCreatedAtAsc(servicePoint);
        }
        if (status != null) {
            return repository.findByStatusOrderByCreatedAtAsc(status);
        }
        return repository.findAllByOrderByCreatedAtAsc();
    }

    @Transactional(readOnly = true)
    public QueueEntry getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new QueueEntryNotFoundException(id));
    }

    /**
     * Memanggil pasien berikutnya di sebuah poli.
     * TODO: method ini terlalu panjang dan bersarang (code smell), perlu di-refactor.
     */
    public QueueEntry callNextPatient(String servicePoint) {
        List<QueueEntry> waiting = repository
                .findByServicePointAndStatusOrderByCreatedAtAsc(servicePoint, QueueEntryStatus.WAITING);
        QueueEntry selected = null;
        if (waiting != null) {
            if (waiting.size() > 0) {
                // 1. cari pasien gawat darurat dulu
                for (QueueEntry e : waiting) {
                    if (e.getPriority() == PriorityLevel.EMERGENCY) {
                        if (selected == null) {
                            selected = e;
                        }
                    }
                }
                // 2. kalau tidak ada, cari pasien lansia
                if (selected == null) {
                    for (QueueEntry e : waiting) {
                        if (e.getPriority() == PriorityLevel.ELDERLY) {
                            if (selected == null) {
                                selected = e;
                            }
                        }
                    }
                }
                // 3. kalau tidak ada juga, cari pasien biasa
                if (selected == null) {
                    for (QueueEntry e : waiting) {
                        if (e.getPriority() == PriorityLevel.NORMAL) {
                            if (selected == null) {
                                selected = e;
                            }
                        }
                    }
                }
            }
        }
        if (selected == null) {
            throw new EmptyQueueException(servicePoint);
        }
        selected.setStatus(QueueEntryStatus.CALLED);
        selected.setCalledAt(LocalDateTime.now());
        return repository.save(selected);
    }

    public QueueEntry updateStatus(Long id, QueueEntryStatus newStatus) {
        QueueEntry entry = getById(id);
        if (!entry.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(entry.getStatus(), newStatus);
        }
        if (newStatus == QueueEntryStatus.CALLED) {
            markAsCalled(entry);
        } else {
            entry.setStatus(newStatus);
        }
        return repository.save(entry);
    }

    private void markAsCalled(QueueEntry entry) {
        entry.setStatus(QueueEntryStatus.CALLED);
        entry.setCalledAt(LocalDateTime.now());
    }
}

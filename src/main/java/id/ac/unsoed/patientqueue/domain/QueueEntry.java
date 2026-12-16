package id.ac.unsoed.patientqueue.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Satu baris antrian pasien di sebuah poli / layanan.
 *
 * Pasien tidak disalin ke tabel ini; yang disimpan hanya {@code patientUuid},
 * yaitu UUID pasien di OpenMRS (kolom {@code person.uuid}). Ini mengikuti cara
 * modul OpenMRS saling merujuk data lewat UUID.
 */
@Entity
@Table(name = "queue_entry", indexes = {
        @Index(name = "idx_queue_service_status", columnList = "service_point,status")
})
public class QueueEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "queue_number", nullable = false)
    private Integer queueNumber;

    @Column(name = "patient_uuid", nullable = false, length = 38)
    private String patientUuid;

    @Column(name = "patient_name", nullable = false, length = 100)
    private String patientName;

    @Column(name = "service_point", nullable = false, length = 50)
    private String servicePoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PriorityLevel priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QueueEntryStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "called_at")
    private LocalDateTime calledAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = QueueEntryStatus.WAITING;
        }
        if (priority == null) {
            priority = PriorityLevel.NORMAL;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getQueueNumber() { return queueNumber; }
    public void setQueueNumber(Integer queueNumber) { this.queueNumber = queueNumber; }

    public String getPatientUuid() { return patientUuid; }
    public void setPatientUuid(String patientUuid) { this.patientUuid = patientUuid; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getServicePoint() { return servicePoint; }
    public void setServicePoint(String servicePoint) { this.servicePoint = servicePoint; }

    public PriorityLevel getPriority() { return priority; }
    public void setPriority(PriorityLevel priority) { this.priority = priority; }

    public QueueEntryStatus getStatus() { return status; }
    public void setStatus(QueueEntryStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getCalledAt() { return calledAt; }
    public void setCalledAt(LocalDateTime calledAt) { this.calledAt = calledAt; }
}

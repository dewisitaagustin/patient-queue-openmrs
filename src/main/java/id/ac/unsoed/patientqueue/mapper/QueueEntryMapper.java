package id.ac.unsoed.patientqueue.mapper;

import id.ac.unsoed.patientqueue.api.model.QueueEntryResponse;
import id.ac.unsoed.patientqueue.api.model.QueuePriority;
import id.ac.unsoed.patientqueue.api.model.QueueStatus;
import id.ac.unsoed.patientqueue.domain.PriorityLevel;
import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Penerjemah antara model API (hasil generate OpenAPI) dan model domain (entity JPA).
 * Dengan begini, perubahan di database tidak langsung merusak kontrak API, dan sebaliknya.
 */
@Component
public class QueueEntryMapper {

    public QueueEntryResponse toResponse(QueueEntry entry) {
        QueueEntryResponse response = new QueueEntryResponse();
        response.setId(entry.getId());
        response.setQueueNumber(entry.getQueueNumber());
        response.setPatientUuid(entry.getPatientUuid());
        response.setPatientName(entry.getPatientName());
        response.setServicePoint(entry.getServicePoint());
        response.setPriority(toApi(entry.getPriority()));
        response.setStatus(toApi(entry.getStatus()));
        response.setCreatedAt(toOffset(entry.getCreatedAt()));
        response.setCalledAt(toOffset(entry.getCalledAt()));
        return response;
    }

    public PriorityLevel toDomain(QueuePriority priority) {
        return priority == null ? PriorityLevel.NORMAL : PriorityLevel.valueOf(priority.name());
    }

    public QueueEntryStatus toDomain(QueueStatus status) {
        return status == null ? null : QueueEntryStatus.valueOf(status.name());
    }

    private QueuePriority toApi(PriorityLevel priority) {
        return priority == null ? null : QueuePriority.valueOf(priority.name());
    }

    private QueueStatus toApi(QueueEntryStatus status) {
        return status == null ? null : QueueStatus.valueOf(status.name());
    }

    private OffsetDateTime toOffset(LocalDateTime time) {
        return time == null ? null : time.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }
}

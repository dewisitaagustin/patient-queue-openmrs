package id.ac.unsoed.patientqueue.controller;

import id.ac.unsoed.patientqueue.api.QueueApi;
import id.ac.unsoed.patientqueue.api.model.QueueEntryRequest;
import id.ac.unsoed.patientqueue.api.model.QueueEntryResponse;
import id.ac.unsoed.patientqueue.api.model.QueueStatus;
import id.ac.unsoed.patientqueue.api.model.StatusUpdateRequest;
import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.mapper.QueueEntryMapper;
import id.ac.unsoed.patientqueue.service.QueueService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Implementasi dari interface {@link QueueApi}.
 *
 * QueueApi TIDAK ditulis manual: ia di-generate dari docs/forward-engineering/openapi.yaml
 * (lihat folder target/generated-sources/openapi setelah `mvn compile`).
 * Semua anotasi @PostMapping, @GetMapping, @PathVariable, @RequestBody ada di interface itu,
 * jadi controller ini hanya berisi logika, tanpa mengulang anotasi.
 */
@RestController
public class QueueController implements QueueApi {

    private final QueueService queueService;
    private final QueueEntryMapper mapper;

    public QueueController(QueueService queueService, QueueEntryMapper mapper) {
        this.queueService = queueService;
        this.mapper = mapper;
    }

    @Override
    public ResponseEntity<QueueEntryResponse> createQueueEntry(QueueEntryRequest queueEntryRequest) {
        QueueEntry created = queueService.registerPatient(
                queueEntryRequest.getPatientUuid(),
                queueEntryRequest.getPatientName(),
                queueEntryRequest.getServicePoint(),
                mapper.toDomain(queueEntryRequest.getPriority()));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(created));
    }

    @Override
    public ResponseEntity<List<QueueEntryResponse>> listQueueEntries(QueueStatus status, String servicePoint) {
        List<QueueEntryResponse> body = queueService.findEntries(mapper.toDomain(status), servicePoint)
                .stream()
                .map(mapper::toResponse)
                .toList();
        return ResponseEntity.ok(body);
    }

    @Override
    public ResponseEntity<QueueEntryResponse> getQueueEntry(Long id) {
        return ResponseEntity.ok(mapper.toResponse(queueService.getById(id)));
    }

    @Override
    public ResponseEntity<QueueEntryResponse> updateQueueEntryStatus(Long id, StatusUpdateRequest statusUpdateRequest) {
        QueueEntry updated = queueService.updateStatus(id, mapper.toDomain(statusUpdateRequest.getStatus()));
        return ResponseEntity.ok(mapper.toResponse(updated));
    }

    @Override
    public ResponseEntity<QueueEntryResponse> callNextPatient(String servicePoint) {
        return ResponseEntity.ok(mapper.toResponse(queueService.callNextPatient(servicePoint)));
    }
}

package id.ac.unsoed.patientqueue.controller;

import id.ac.unsoed.patientqueue.domain.PriorityLevel;
import id.ac.unsoed.patientqueue.domain.QueueEntry;
import id.ac.unsoed.patientqueue.domain.QueueEntryStatus;
import id.ac.unsoed.patientqueue.exception.EmptyQueueException;
import id.ac.unsoed.patientqueue.exception.QueueEntryNotFoundException;
import id.ac.unsoed.patientqueue.mapper.QueueEntryMapper;
import id.ac.unsoed.patientqueue.service.QueueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test lapisan web: memastikan endpoint sesuai kontrak openapi.yaml
 * (URL, kode status HTTP, dan bentuk JSON).
 */
@WebMvcTest(QueueController.class)
@Import(QueueEntryMapper.class)
class QueueControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private QueueService queueService;

    private QueueEntry sampleEntry() {
        QueueEntry e = new QueueEntry();
        e.setId(1L);
        e.setQueueNumber(1);
        e.setPatientUuid("5946f880-b197-400b-9caa-a3c661d23041");
        e.setPatientName("Budi Santoso");
        e.setServicePoint("POLI_UMUM");
        e.setPriority(PriorityLevel.NORMAL);
        e.setStatus(QueueEntryStatus.WAITING);
        e.setCreatedAt(LocalDateTime.now());
        return e;
    }

    @Test
    void createQueueEntry_returns201WithJson() throws Exception {
        when(queueService.registerPatient(any(), any(), any(), any())).thenReturn(sampleEntry());

        String body = """
                {
                  "patientUuid": "5946f880-b197-400b-9caa-a3c661d23041",
                  "patientName": "Budi Santoso",
                  "servicePoint": "POLI_UMUM"
                }
                """;

        mockMvc.perform(post("/api/v1/queue-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.queueNumber").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.priority").value("NORMAL"));
    }

    @Test
    void createQueueEntry_missingRequiredField_returns400() throws Exception {
        String body = """
                { "patientName": "Tanpa UUID" }
                """;

        mockMvc.perform(post("/api/v1/queue-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getQueueEntry_notFound_returns404() throws Exception {
        when(queueService.getById(99L)).thenThrow(new QueueEntryNotFoundException(99L));

        mockMvc.perform(get("/api/v1/queue-entries/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUEUE_ENTRY_NOT_FOUND"));
    }

    @Test
    void callNextPatient_emptyQueue_returns404() throws Exception {
        when(queueService.callNextPatient(eq("POLI_GIGI"))).thenThrow(new EmptyQueueException("POLI_GIGI"));

        mockMvc.perform(post("/api/v1/service-points/POLI_GIGI/call-next"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("QUEUE_EMPTY"));
    }
}

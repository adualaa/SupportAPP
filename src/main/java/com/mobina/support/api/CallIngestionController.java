package com.mobina.support.api;

import com.mobina.support.domain.MessageSource;
import com.mobina.support.domain.Ticket;
import com.mobina.support.service.TicketService;
import com.mobina.support.storage.RecordingStorage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;

/**
 * Receives inbound call recordings and transcripts from an integration (PBX,
 * MOBINA connector, etc.) and turns them into a support ticket with the
 * recording attached.
 */
@RestController
@RequestMapping("/api/calls")
public class CallIngestionController {

    private final IntegrationAuthorizer authorizer;
    private final RecordingStorage recordingStorage;
    private final TicketService ticketService;

    public CallIngestionController(IntegrationAuthorizer authorizer,
                                   RecordingStorage recordingStorage,
                                   TicketService ticketService) {
        this.authorizer = authorizer;
        this.recordingStorage = recordingStorage;
        this.ticketService = ticketService;
    }

    @PostMapping("/ingest")
    public ResponseEntity<ApiModels.IngestCallResponse> ingest(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,
            @RequestBody ApiModels.IngestCallRequest req) {

        if (!authorizer.isAuthorised(apiKey)) {
            return ResponseEntity.status(401).build();
        }

        String recordingId = null;
        if (req.recordingBase64() != null && !req.recordingBase64().isBlank()) {
            byte[] bytes = Base64.getMimeDecoder().decode(req.recordingBase64());
            recordingId = recordingStorage.save(bytes);
        }

        String transcript = req.transcript() == null ? "" : req.transcript().trim();
        Ticket ticket = ticketService.createTicket(
                req.subject() == null || req.subject().isBlank() ? "Inbound call" : req.subject(),
                req.customerName() == null || req.customerName().isBlank() ? "Unknown caller" : req.customerName(),
                req.customerContact() == null || req.customerContact().isBlank() ? "unknown" : req.customerContact(),
                transcript.isBlank() ? null : transcript,
                MessageSource.TRANSCRIPT
        );

        if (recordingId != null) {
            ticketService.attachRecording(ticket.getId(), recordingId, req.mimeType(), req.durationSec());
        }

        return ResponseEntity.ok(new ApiModels.IngestCallResponse(ticket.getId(), recordingId));
    }
}

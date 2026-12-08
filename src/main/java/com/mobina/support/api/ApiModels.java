package com.mobina.support.api;

import com.mobina.support.domain.MessageAuthor;
import com.mobina.support.domain.MessageSource;
import com.mobina.support.domain.SuggestionDecision;

import java.time.Instant;
import java.util.List;

/**
 * Request and response payloads exchanged with the REST API.
 */
public final class ApiModels {

    private ApiModels() {
    }

    public record CreateTicketRequest(String subject, String customerName, String customerContact) {
    }

    public record AddMessageRequest(MessageAuthor author, String content, MessageSource source) {
    }

    public record IngestCallRequest(
            String customerContact,
            String customerName,
            String subject,
            String transcript,
            String recordingBase64,
            String mimeType,
            Long durationSec
    ) {
    }

    public record DecideSuggestionRequest(SuggestionDecision decision, String decidedBy) {
    }

    public record TicketSummary(
            Long id,
            String subject,
            String customerName,
            String customerContact,
            String status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record TicketDetail(
            Long id,
            String subject,
            String customerName,
            String customerContact,
            String status,
            Instant createdAt,
            Instant updatedAt,
            RecordingView recording,
            List<MessageView> messages,
            List<SuggestionView> suggestions
    ) {
    }

    public record MessageView(Long id, String author, String content, String source, Instant createdAt) {
    }

    public record SuggestionView(
            Long id,
            Long suggestedTicketId,
            double score,
            String summary,
            String decision,
            String decidedBy,
            Instant decidedAt
    ) {
    }

    public record RecordingView(
            Long id,
            String recordingId,
            String mimeType,
            Long durationSec,
            boolean transcribed,
            Instant archivedAt
    ) {
    }

    public record IngestCallResponse(Long ticketId, String recordingId) {
    }
}

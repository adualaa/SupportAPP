package com.mobina.support.api;

import com.mobina.support.domain.*;
import com.mobina.support.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ResponseEntity<ApiModels.TicketSummary> create(@RequestBody ApiModels.CreateTicketRequest req) {
        Ticket t = ticketService.createTicket(req.subject(), req.customerName(), req.customerContact(), null);
        return ResponseEntity.ok(toSummary(t));
    }

    @GetMapping
    public List<ApiModels.TicketSummary> list(@RequestParam(required = false) TicketStatus status) {
        return ticketService.listTickets(status).stream().map(this::toSummary).toList();
    }

    @GetMapping("/{id}")
    public ApiModels.TicketDetail get(@PathVariable Long id) {
        Ticket t = ticketService.getTicket(id);
        List<TicketMessage> messages = ticketService.transcript(id);
        List<SolutionSuggestion> suggestions = ticketService.computeSuggestions(id);
        RecordingRef recording = ticketService.recordingOf(id);
        return new ApiModels.TicketDetail(
                t.getId(),
                t.getSubject(),
                t.getCustomerName(),
                t.getCustomerContact(),
                t.getStatus().name(),
                t.getCreatedAt(),
                t.getUpdatedAt(),
                toRecordingView(recording),
                messages.stream().map(this::toMessageView).toList(),
                suggestions.stream().map(this::toSuggestionView).toList()
        );
    }

    @PostMapping("/{id}/messages")
    public ApiModels.MessageView addMessage(@PathVariable Long id,
                                            @RequestBody ApiModels.AddMessageRequest req) {
        MessageSource source = req.source() == null ? MessageSource.TEXT : req.source();
        TicketMessage m = ticketService.addMessage(id, req.author(), req.content(), source);
        return toMessageView(m);
    }

    @PostMapping("/{id}/resolve")
    public ApiModels.TicketSummary resolve(@PathVariable Long id) {
        return toSummary(ticketService.resolveTicket(id));
    }

    @PostMapping("/{id}/close")
    public ApiModels.TicketSummary close(@PathVariable Long id) {
        return toSummary(ticketService.closeTicket(id));
    }

    @GetMapping("/{id}/suggestions")
    public List<ApiModels.SuggestionView> suggestions(@PathVariable Long id) {
        return ticketService.computeSuggestions(id).stream().map(this::toSuggestionView).toList();
    }

    @PostMapping("/{id}/suggestions/{suggestionId}/decide")
    public ApiModels.SuggestionView decide(@PathVariable Long id,
                                           @PathVariable Long suggestionId,
                                           @RequestBody ApiModels.DecideSuggestionRequest req) {
        SolutionSuggestion s = ticketService.decideSuggestion(id, suggestionId, req.decision(), req.decidedBy());
        return toSuggestionView(s);
    }

    private ApiModels.TicketSummary toSummary(Ticket t) {
        return new ApiModels.TicketSummary(
                t.getId(),
                t.getSubject(),
                t.getCustomerName(),
                t.getCustomerContact(),
                t.getStatus().name(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }

    private ApiModels.MessageView toMessageView(TicketMessage m) {
        return new ApiModels.MessageView(
                m.getId(),
                m.getAuthor().name(),
                m.getContent(),
                m.getSource().name(),
                m.getCreatedAt()
        );
    }

    private ApiModels.SuggestionView toSuggestionView(SolutionSuggestion s) {
        return new ApiModels.SuggestionView(
                s.getId(),
                s.getSuggestedTicketId(),
                s.getScore(),
                s.getSummary(),
                s.getDecision().name(),
                s.getDecidedBy(),
                s.getDecidedAt()
        );
    }

    private ApiModels.RecordingView toRecordingView(RecordingRef r) {
        if (r == null) {
            return null;
        }
        return new ApiModels.RecordingView(
                r.getId(),
                r.getRecordingId(),
                r.getMimeType(),
                r.getDurationSec(),
                r.isTranscribed(),
                r.getArchivedAt()
        );
    }
}

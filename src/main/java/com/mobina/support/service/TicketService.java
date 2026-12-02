package com.mobina.support.service;

import com.mobina.support.ai.KnowledgeAdvisor;
import com.mobina.support.domain.MessageAuthor;
import com.mobina.support.domain.MessageSource;
import com.mobina.support.domain.RecordingRef;
import com.mobina.support.domain.SolutionSuggestion;
import com.mobina.support.domain.SuggestionDecision;
import com.mobina.support.domain.Ticket;
import com.mobina.support.domain.TicketMessage;
import com.mobina.support.domain.TicketStatus;
import com.mobina.support.repository.SolutionSuggestionRepository;
import com.mobina.support.repository.TicketMessageRepository;
import com.mobina.support.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketMessageRepository ticketMessageRepository;
    private final SolutionSuggestionRepository suggestionRepository;
    private final KnowledgeAdvisor advisor;

    public TicketService(TicketRepository ticketRepository,
                         TicketMessageRepository ticketMessageRepository,
                         SolutionSuggestionRepository suggestionRepository,
                         KnowledgeAdvisor advisor) {
        this.ticketRepository = ticketRepository;
        this.ticketMessageRepository = ticketMessageRepository;
        this.suggestionRepository = suggestionRepository;
        this.advisor = advisor;
    }

    @Transactional
    public Ticket createTicket(String subject, String customerName, String customerContact, String firstMessage) {
        return createTicket(subject, customerName, customerContact, firstMessage, MessageSource.TEXT);
    }

    @Transactional
    public Ticket createTicket(String subject, String customerName, String customerContact,
                               String firstMessage, MessageSource firstMessageSource) {
        Ticket ticket = new Ticket();
        ticket.setSubject(subject);
        ticket.setCustomerName(customerName);
        ticket.setCustomerContact(customerContact);
        ticket.setStatus(TicketStatus.OPEN);
        ticket = ticketRepository.save(ticket);
        if (firstMessage != null && !firstMessage.isBlank()) {
            addMessage(ticket.getId(), MessageAuthor.CUSTOMER, firstMessage, firstMessageSource);
        }
        return ticket;
    }

    @Transactional
    public Ticket attachRecording(Long ticketId, String recordingId, String mimeType, Long durationSec) {
        Ticket ticket = requireTicket(ticketId);
        RecordingRef ref = new RecordingRef();
        ref.setRecordingId(recordingId);
        ref.setMimeType(mimeType);
        ref.setDurationSec(durationSec);
        ref.setTicket(ticket);
        ticket.setRecordingRef(ref);
        return ticketRepository.save(ticket);
    }

    @Transactional(readOnly = true)
    public RecordingRef recordingOf(Long ticketId) {
        Ticket ticket = requireTicket(ticketId);
        return ticket.getRecordingRef();
    }

    @Transactional
    public TicketMessage addMessage(Long ticketId, MessageAuthor author, String content) {
        return addMessage(ticketId, author, content, MessageSource.TEXT);
    }

    @Transactional
    public TicketMessage addMessage(Long ticketId, MessageAuthor author, String content, MessageSource source) {
        Ticket ticket = requireTicket(ticketId);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new IllegalStateException("Cannot add a message to a closed ticket.");
        }
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
        }
        TicketMessage message = new TicketMessage();
        message.setTicket(ticket);
        message.setAuthor(author);
        message.setContent(content);
        message.setSource(source);
        return ticketMessageRepository.save(message);
    }

    @Transactional
    public Ticket resolveTicket(Long ticketId) {
        Ticket ticket = requireTicket(ticketId);
        ticket.setStatus(TicketStatus.RESOLVED);
        return ticket;
    }

    @Transactional
    public Ticket closeTicket(Long ticketId) {
        Ticket ticket = requireTicket(ticketId);
        ticket.setStatus(TicketStatus.CLOSED);
        return ticket;
    }

    @Transactional(readOnly = true)
    public List<Ticket> listTickets(TicketStatus status) {
        if (status == null) {
            return ticketRepository.findAll();
        }
        return ticketRepository.findByStatusOrderByIdDesc(status);
    }

    @Transactional(readOnly = true)
    public Ticket getTicket(Long id) {
        return requireTicket(id);
    }

    @Transactional(readOnly = true)
    public List<TicketMessage> transcript(Long ticketId) {
        requireTicket(ticketId);
        return ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    /**
     * Compute (if not already present) and return the suggestions for a ticket.
     * Idempotent: repeated calls do not duplicate suggestions.
     */
    @Transactional
    public List<SolutionSuggestion> computeSuggestions(Long ticketId) {
        Ticket ticket = requireTicket(ticketId);
        List<SolutionSuggestion> existing = suggestionRepository.findByTicketIdOrderByScoreDesc(ticketId);
        if (!existing.isEmpty()) {
            return existing;
        }
        List<TicketMessage> transcript = ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
        List<KnowledgeAdvisor.Suggestion> raw = advisor.suggest(ticket, transcript);
        for (KnowledgeAdvisor.Suggestion s : raw) {
            SolutionSuggestion sug = new SolutionSuggestion();
            sug.setTicket(ticket);
            sug.setSuggestedTicketId(s.suggestedTicketId());
            sug.setScore(s.score());
            sug.setSummary(s.summary());
            sug.setDecision(SuggestionDecision.PENDING);
            suggestionRepository.save(sug);
        }
        return suggestionRepository.findByTicketIdOrderByScoreDesc(ticketId);
    }

    @Transactional
    public SolutionSuggestion decideSuggestion(Long ticketId, Long suggestionId,
                                               SuggestionDecision decision, String decidedBy) {
        requireTicket(ticketId);
        SolutionSuggestion sug = suggestionRepository.findById(suggestionId)
                .orElseThrow(() -> new IllegalArgumentException("Suggestion not found: " + suggestionId));
        if (!sug.getTicket().getId().equals(ticketId)) {
            throw new IllegalArgumentException("Suggestion does not belong to ticket " + ticketId);
        }
        sug.setDecision(decision);
        sug.setDecidedAt(Instant.now());
        sug.setDecidedBy(decidedBy);
        return sug;
    }

    private Ticket requireTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found: " + id));
    }
}

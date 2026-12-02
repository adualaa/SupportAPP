package com.mobina.support.ai;

import com.mobina.support.domain.MessageAuthor;
import com.mobina.support.domain.Ticket;
import com.mobina.support.domain.TicketMessage;
import com.mobina.support.domain.TicketStatus;
import com.mobina.support.repository.TicketMessageRepository;
import com.mobina.support.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LocalKnowledgeAdvisorTest {

    private TicketRepository ticketRepository;
    private TicketMessageRepository ticketMessageRepository;
    private LocalKnowledgeAdvisor advisor;

    @BeforeEach
    void setUp() {
        ticketRepository = mock(TicketRepository.class);
        ticketMessageRepository = mock(TicketMessageRepository.class);
        advisor = new LocalKnowledgeAdvisor(ticketRepository, ticketMessageRepository, 5, 0.05);
    }

    @Test
    void suggestsResolvedTicketWhenTranscriptsOverlap() {
        Ticket query = ticket(1L, "vpn login fails", TicketStatus.IN_PROGRESS);
        List<TicketMessage> queryTranscript = List.of(
                message(1L, query, MessageAuthor.CUSTOMER, "my vpn login keeps failing after the password reset"),
                message(2L, query, MessageAuthor.AGENT, "please try resetting the vpn credentials again")
        );

        Ticket resolved = ticket(2L, "vpn access problem", TicketStatus.RESOLVED);
        List<TicketMessage> resolvedTranscript = List.of(
                message(3L, resolved, MessageAuthor.CUSTOMER, "vpn login fails every morning"),
                message(4L, resolved, MessageAuthor.AGENT, "we reset the vpn credentials and it worked")
        );

        when(ticketRepository.findByStatusOrderByIdDesc(TicketStatus.RESOLVED)).thenReturn(List.of(resolved));
        when(ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(2L)).thenReturn(resolvedTranscript);

        List<KnowledgeAdvisor.Suggestion> suggestions = advisor.suggest(query, queryTranscript);

        assertThat(suggestions).hasSize(1);
        KnowledgeAdvisor.Suggestion s = suggestions.get(0);
        assertThat(s.suggestedTicketId()).isEqualTo(2L);
        assertThat(s.score()).isGreaterThan(0.0);
    }

    @Test
    void doesNotSuggestWhenNoOverlap() {
        Ticket query = ticket(1L, "billing invoice", TicketStatus.IN_PROGRESS);
        List<TicketMessage> queryTranscript = List.of(
                message(1L, query, MessageAuthor.CUSTOMER, "i need a copy of last month invoice")
        );

        Ticket resolved = ticket(2L, "vpn issue", TicketStatus.RESOLVED);
        List<TicketMessage> resolvedTranscript = List.of(
                message(3L, resolved, MessageAuthor.CUSTOMER, "the vpn password expired"),
                message(4L, resolved, MessageAuthor.AGENT, "reset credentials resolved the vpn login")
        );

        when(ticketRepository.findByStatusOrderByIdDesc(TicketStatus.RESOLVED)).thenReturn(List.of(resolved));
        when(ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(2L)).thenReturn(resolvedTranscript);

        List<KnowledgeAdvisor.Suggestion> suggestions = advisor.suggest(query, queryTranscript);

        assertThat(suggestions).isEmpty();
    }

    @Test
    void skipsSelfWhenQueryIsItselfResolved() {
        Ticket query = ticket(1L, "vpn login fails", TicketStatus.RESOLVED);
        List<TicketMessage> queryTranscript = List.of(
                message(1L, query, MessageAuthor.CUSTOMER, "vpn login fails after password reset")
        );

        when(ticketRepository.findByStatusOrderByIdDesc(TicketStatus.RESOLVED)).thenReturn(List.of(query));

        List<KnowledgeAdvisor.Suggestion> suggestions = advisor.suggest(query, queryTranscript);

        assertThat(suggestions).isEmpty();
        verify(ticketMessageRepository, never()).findByTicketIdOrderByCreatedAtAsc(anyLong());
    }

    private Ticket ticket(long id, String subject, TicketStatus status) {
        Ticket t = new Ticket();
        t.setId(id);
        t.setSubject(subject);
        t.setStatus(status);
        t.setCustomerName("tester");
        t.setCustomerContact("test@example.com");
        return t;
    }

    private TicketMessage message(long id, Ticket ticket, MessageAuthor author, String content) {
        TicketMessage m = new TicketMessage();
        m.setId(id);
        m.setTicket(ticket);
        m.setAuthor(author);
        m.setContent(content);
        return m;
    }
}

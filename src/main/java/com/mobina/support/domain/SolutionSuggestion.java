package com.mobina.support.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * A suggestion produced by the {@link com.mobina.support.ai.KnowledgeAdvisor},
 * pointing at a previously resolved ticket whose transcript is offered as
 * relevant prior art for the current ticket.
 */
@Entity
public class SolutionSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id")
    private Ticket ticket;

    @Column(nullable = false)
    private Long suggestedTicketId;

    @Column(nullable = false)
    private double score;

    @Column(length = 2000)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SuggestionDecision decision = SuggestionDecision.PENDING;

    private Instant decidedAt;

    @Column(length = 100)
    private String decidedBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
    }

    public Long getSuggestedTicketId() {
        return suggestedTicketId;
    }

    public void setSuggestedTicketId(Long suggestedTicketId) {
        this.suggestedTicketId = suggestedTicketId;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public SuggestionDecision getDecision() {
        return decision;
    }

    public void setDecision(SuggestionDecision decision) {
        this.decision = decision;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }

    public String getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(String decidedBy) {
        this.decidedBy = decidedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

package com.mobina.support.ai;

import com.mobina.support.domain.Ticket;
import com.mobina.support.domain.TicketMessage;

import java.util.List;

/**
 * Replaceable AI/ASR integration seam.
 * <p>
 * Implementations produce solution suggestions for a ticket by consulting a
 * knowledge source. The default implementation works entirely offline against
 * previously resolved transcripts; a production deployment could substitute an
 * external LLM, an ASR corpus, or a vendor knowledge base without touching the
 * rest of the application.
 */
public interface KnowledgeAdvisor {

    /**
     * Produce zero or more suggestions for the given ticket based on its
     * current transcript.
     *
     * @param ticket      the ticket being worked on
     * @param transcript  the ordered messages of that ticket
     * @return ranked suggestions, highest relevance first
     */
    List<Suggestion> suggest(Ticket ticket, List<TicketMessage> transcript);

    /**
     * A scored suggestion pointing at a previously resolved ticket whose
     * transcript is offered as relevant prior art.
     *
     * @param suggestedTicketId id of the resolved ticket being suggested
     * @param score             relevance score in the range [0, 1]
     * @param summary           human-readable summary shown to the agent
     */
    record Suggestion(Long suggestedTicketId, double score, String summary) {
    }
}

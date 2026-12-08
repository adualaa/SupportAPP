package com.mobina.support.ai;

import com.mobina.support.domain.MessageAuthor;
import com.mobina.support.domain.Ticket;
import com.mobina.support.domain.TicketMessage;
import com.mobina.support.domain.TicketStatus;
import com.mobina.support.repository.TicketMessageRepository;
import com.mobina.support.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Offline advisor that retrieves resolved ticket transcripts and ranks them by
 * token-overlap similarity against the requesting ticket's transcript. No
 * external AI or ASR service is contacted.
 */
@Component
public class LocalKnowledgeAdvisor implements KnowledgeAdvisor {

    private final TicketRepository ticketRepository;
    private final TicketMessageRepository ticketMessageRepository;
    private final int maxSuggestions;
    private final double minScore;

    public LocalKnowledgeAdvisor(TicketRepository ticketRepository,
                                 TicketMessageRepository ticketMessageRepository,
                                 @Value("${support.advisor.max-suggestions:5}") int maxSuggestions,
                                 @Value("${support.advisor.min-score:0.05}") double minScore) {
        this.ticketRepository = ticketRepository;
        this.ticketMessageRepository = ticketMessageRepository;
        this.maxSuggestions = maxSuggestions;
        this.minScore = minScore;
    }

    @Override
    public List<Suggestion> suggest(Ticket ticket, List<TicketMessage> transcript) {
        Set<String> queryTokens = tokenize(joinTranscript(transcript));

        List<Ticket> resolved = ticketRepository.findByStatusOrderByIdDesc(TicketStatus.RESOLVED);

        List<Suggestion> all = new ArrayList<>();
        for (Ticket candidate : resolved) {
            if (candidate.getId().equals(ticket.getId())) {
                continue;
            }
            List<TicketMessage> candidateTranscript =
                    ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(candidate.getId());
            Set<String> candidateTokens = tokenize(joinTranscript(candidateTranscript));
            double score = cosineOverlap(queryTokens, candidateTokens);
            if (score >= minScore) {
                String summary = summarize(candidate, candidateTranscript);
                all.add(new Suggestion(candidate.getId(), score, summary));
            }
        }

        all.sort(Comparator.comparingDouble(Suggestion::score).reversed());
        if (all.size() > maxSuggestions) {
            return all.subList(0, maxSuggestions);
        }
        return all;
    }

    private static String joinTranscript(List<TicketMessage> transcript) {
        if (transcript == null || transcript.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (TicketMessage m : transcript) {
            if (m.getContent() != null) {
                sb.append(m.getContent()).append(' ');
            }
        }
        return sb.toString();
    }

    private static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(t -> t.length() > 2)
                .collect(Collectors.toSet());
    }

    private static double cosineOverlap(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Set<String> smaller = a.size() <= b.size() ? a : b;
        Set<String> larger = a.size() <= b.size() ? b : a;
        int intersection = 0;
        for (String t : smaller) {
            if (larger.contains(t)) {
                intersection++;
            }
        }
        if (intersection == 0) {
            return 0.0;
        }
        return intersection / (Math.sqrt(a.size()) * Math.sqrt(b.size()));
    }

    private static String summarize(Ticket candidate, List<TicketMessage> transcript) {
        String lastAgent = transcript.stream()
                .filter(m -> m.getAuthor() == MessageAuthor.AGENT || m.getAuthor() == MessageAuthor.SYSTEM)
                .reduce((first, second) -> second)
                .map(TicketMessage::getContent)
                .orElse("");
        String snippet = lastAgent.length() > 140 ? lastAgent.substring(0, 140) + "..." : lastAgent;
        return "Resolved ticket #" + candidate.getId() + " (" + candidate.getSubject() + ")"
                + (snippet == null || snippet.isBlank() ? "" : " \u2014 " + snippet);
    }
}

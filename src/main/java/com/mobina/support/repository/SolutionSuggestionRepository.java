package com.mobina.support.repository;

import com.mobina.support.domain.SolutionSuggestion;
import com.mobina.support.domain.SuggestionDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SolutionSuggestionRepository extends JpaRepository<SolutionSuggestion, Long> {

    List<SolutionSuggestion> findByTicketIdOrderByScoreDesc(Long ticketId);

    List<SolutionSuggestion> findByDecision(SuggestionDecision decision);
}

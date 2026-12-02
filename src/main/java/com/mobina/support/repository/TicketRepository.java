package com.mobina.support.repository;

import com.mobina.support.domain.Ticket;
import com.mobina.support.domain.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByStatusIn(Collection<TicketStatus> statuses);

    List<Ticket> findByStatusOrderByIdDesc(TicketStatus status);
}

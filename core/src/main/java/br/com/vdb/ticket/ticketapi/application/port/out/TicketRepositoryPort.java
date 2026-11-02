package br.com.vdb.ticket.ticketapi.application.port.out;

import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepositoryPort {

    Ticket save(Ticket ticket);

    Optional<Ticket> findById(Long id);

    Optional<Ticket> findByIdWithOptimisticLock(Long id);

    int updateTimeoutTickets(LocalDateTime limitDate, LocalDateTime now);

    PageResult<Ticket> findTickets(String userEmail, TicketStatus status, LocalDateTime startDate,
                                   LocalDateTime endDate, int page, int size);

    List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate);

    List<Ticket> findTopPriorityTickets(TicketStatus status, int limit);

}

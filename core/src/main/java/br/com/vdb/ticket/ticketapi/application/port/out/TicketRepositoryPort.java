package br.com.vdb.ticket.ticketapi.application.port.out;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface TicketRepositoryPort {

    /**
     * Saves the ticket, checking its version.
     *
     * @throws br.com.vdb.ticket.ticketapi.domain.exception.ConcurrentTicketUpdateException when the ticket was
     *                                                                                       changed after it was read
     */
    Ticket save(Ticket ticket);

    Optional<Ticket> findById(Long id);

    /**
     * Times out, in one batch, OPEN tickets created before {@code limitDate}, incrementing their version.
     *
     * @return the number of tickets changed, lower than {@code batchSize} when no more tickets are pending
     */
    int timeOutOpenTickets(LocalDateTime limitDate, LocalDateTime now, int batchSize);

    PageResult<Ticket> findTickets(TicketFilter filter, int page, int size);

    Map<TicketStatus, Long> countByStatus(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Locks and returns the first OPEN tickets in queue order, skipping tickets locked by other transactions. The
     * locks last until the current transaction ends.
     */
    List<Ticket> lockNextInQueue(int limit);

    PageResult<Ticket> findQueue(int page, int size);

}

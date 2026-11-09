package br.com.vdb.ticket.ticketapi.application.port.in;

import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;

import java.util.List;

/**
 * The processing queue holds the OPEN tickets, ordered by highest priority first and then by oldest creation date.
 */
public interface TicketQueueUseCase {

    /**
     * Takes up to {@code limit} tickets from the head of the queue and moves them to IN_PROGRESS. Concurrent callers
     * never receive the same ticket.
     *
     * @return the tickets now in progress, empty when the queue is empty
     */
    List<Ticket> processNext(int limit);

    /**
     * Shows the queue in processing order without changing it.
     */
    PageResult<Ticket> getQueue(int page, int size);

}

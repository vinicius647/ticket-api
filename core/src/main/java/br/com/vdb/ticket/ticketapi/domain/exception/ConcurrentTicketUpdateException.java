package br.com.vdb.ticket.ticketapi.domain.exception;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_CONCURRENTLY_MODIFIED;

/**
 * Thrown when a ticket was changed between being read and being saved.
 */
public class ConcurrentTicketUpdateException extends RuntimeException {

    public ConcurrentTicketUpdateException(Throwable cause) {
        super(TICKET_CONCURRENTLY_MODIFIED, cause);
    }
}

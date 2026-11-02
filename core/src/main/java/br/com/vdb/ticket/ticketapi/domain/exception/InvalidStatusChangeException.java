package br.com.vdb.ticket.ticketapi.domain.exception;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_STATUS_CHANGE;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(TicketStatus oldStatus, TicketStatus newStatus) {
        super(String.format(INVALID_STATUS_CHANGE, oldStatus, newStatus));
    }
}

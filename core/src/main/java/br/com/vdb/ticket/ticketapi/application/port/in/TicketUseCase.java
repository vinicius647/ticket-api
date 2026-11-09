package br.com.vdb.ticket.ticketapi.application.port.in;

import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;

import java.time.LocalDateTime;
import java.util.List;

public interface TicketUseCase {

    Ticket createTicket(CreateTicketCommand command, String userEmail);

    void updateTicket(UpdateTicketCommand command);

    PageResult<Ticket> getTickets(TicketFilter filter, int page, int size);

    /**
     * Applies a client-requested transition. OPEN to IN_PROGRESS is rejected, since it belongs to the queue.
     */
    Ticket changeStatus(Long ticketId, TicketStatus newStatus);

    /**
     * Counts tickets in each status, including statuses with no tickets. Both dates are optional.
     */
    List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate);

    Ticket getTicketById(Long ticketId);

}

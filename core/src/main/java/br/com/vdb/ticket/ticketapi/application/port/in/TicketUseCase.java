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

    PageResult<Ticket> getTickets(TicketStatus status, LocalDateTime startDate, LocalDateTime endDate,
                                  int page, int size, String userEmail);

    void changeStatus(Long ticketId, TicketStatus newStatus);

    /**
     * Moves a ticket to IN_PROGRESS.
     *
     * @return false when the ticket's current status does not allow the transition
     */
    boolean startProgress(Long ticketId);

    List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate);

    Ticket getTicketById(Long ticketId);

    List<Ticket> getTop10PriorityOpenTickets();

}

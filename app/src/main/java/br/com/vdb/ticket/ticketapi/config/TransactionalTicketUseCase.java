package br.com.vdb.ticket.ticketapi.config;

import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
public class TransactionalTicketUseCase implements TicketUseCase {

    private final TicketUseCase delegate;

    @Transactional
    @Override
    public Ticket createTicket(CreateTicketCommand command, String userEmail) {
        return delegate.createTicket(command, userEmail);
    }

    @Transactional
    @Override
    public void updateTicket(UpdateTicketCommand command) {
        delegate.updateTicket(command);
    }

    @Transactional(readOnly = true)
    @Override
    public PageResult<Ticket> getTickets(TicketStatus status, LocalDateTime startDate, LocalDateTime endDate,
                                         int page, int size, String userEmail) {
        return delegate.getTickets(status, startDate, endDate, page, size, userEmail);
    }

    @Transactional
    @Override
    public void changeStatus(Long ticketId, TicketStatus newStatus) {
        delegate.changeStatus(ticketId, newStatus);
    }

    @Transactional
    @Override
    public boolean startProgress(Long ticketId) {
        return delegate.startProgress(ticketId);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate) {
        return delegate.getSummary(startDate, endDate);
    }

    @Transactional(readOnly = true)
    @Override
    public Ticket getTicketById(Long ticketId) {
        return delegate.getTicketById(ticketId);
    }

    @Transactional(readOnly = true)
    @Override
    public List<Ticket> getTop10PriorityOpenTickets() {
        return delegate.getTop10PriorityOpenTickets();
    }

}

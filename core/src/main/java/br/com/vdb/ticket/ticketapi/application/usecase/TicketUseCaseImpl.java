package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.exception.InvalidStatusChangeException;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_ID_MANDATORY;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_NOT_FOUND;

public class TicketUseCaseImpl implements TicketUseCase {

    private final TicketRepositoryPort repository;

    public TicketUseCaseImpl(TicketRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Ticket createTicket(CreateTicketCommand command, String userEmail) {
        var ticket = Ticket.create(command.name(), userEmail, command.description(), command.priority());
        return repository.save(ticket);
    }

    @Override
    public void updateTicket(UpdateTicketCommand command) {
        if (Objects.isNull(command.id())) {
            throw new TicketException(TICKET_ID_MANDATORY);
        }

        var ticket = findForChange(command.id());
        ticket.update(command.name(), command.description(), command.status(), command.priority());
        repository.save(ticket);
    }

    @Override
    public PageResult<Ticket> getTickets(TicketStatus status, LocalDateTime startDate, LocalDateTime endDate,
                                         int page, int size, String userEmail) {
        return repository.findTickets(userEmail, status, startDate, endDate, page, size);
    }

    @Override
    public void changeStatus(Long ticketId, TicketStatus newStatus) {
        var ticket = findForChange(ticketId);
        ticket.changeStatus(newStatus);
        repository.save(ticket);
    }

    @Override
    public boolean startProgress(Long ticketId) {
        try {
            changeStatus(ticketId, TicketStatus.IN_PROGRESS);
            return true;
        } catch (InvalidStatusChangeException ex) {
            return false;
        }
    }

    @Override
    public List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate) {
        return repository.getSummary(startDate, endDate);
    }

    @Override
    public Ticket getTicketById(Long ticketId) {
        return repository.findById(ticketId).orElseThrow(() -> new TicketException(TICKET_NOT_FOUND));
    }

    @Override
    public List<Ticket> getTop10PriorityOpenTickets() {
        return repository.findTopPriorityTickets(TicketStatus.OPEN, 10);
    }

    private Ticket findForChange(Long ticketId) {
        return repository.findByIdWithOptimisticLock(ticketId).orElseThrow(() -> new TicketException(TICKET_NOT_FOUND));
    }

}

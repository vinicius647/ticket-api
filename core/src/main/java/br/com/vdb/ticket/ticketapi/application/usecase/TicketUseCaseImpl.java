package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_PERIOD;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.START_PROGRESS_THROUGH_QUEUE;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_ID_MANDATORY;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_NOT_FOUND;

public class TicketUseCaseImpl implements TicketUseCase {

    private final TicketRepositoryPort repository;
    private final Clock clock;

    public TicketUseCaseImpl(TicketRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Ticket createTicket(CreateTicketCommand command, String userEmail) {
        var ticket = Ticket.create(command.name(), userEmail, command.description(), command.priority(),
                LocalDateTime.now(clock));
        return repository.save(ticket);
    }

    @Override
    public void updateTicket(UpdateTicketCommand command) {
        if (Objects.isNull(command.id())) {
            throw new TicketException(TICKET_ID_MANDATORY);
        }

        var ticket = getTicketById(command.id());
        ticket.update(command.name(), command.description(), command.status(), command.priority());
        repository.save(ticket);
    }

    @Override
    public PageResult<Ticket> getTickets(TicketFilter filter, int page, int size) {
        validatePeriod(filter.startDate(), filter.endDate());
        return repository.findTickets(filter, page, size);
    }

    @Override
    public Ticket changeStatus(Long ticketId, TicketStatus newStatus) {
        var ticket = getTicketById(ticketId);

        if (ticket.getStatus() == TicketStatus.OPEN && newStatus == TicketStatus.IN_PROGRESS) {
            throw new TicketException(START_PROGRESS_THROUGH_QUEUE);
        }

        ticket.changeStatus(newStatus, LocalDateTime.now(clock));
        return repository.save(ticket);
    }

    @Override
    public List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate) {
        validatePeriod(startDate, endDate);
        var counts = repository.countByStatus(startDate, endDate);
        return Arrays.stream(TicketStatus.values())
                .map(status -> new TicketSummary(status, counts.getOrDefault(status, 0L)))
                .toList();
    }

    @Override
    public Ticket getTicketById(Long ticketId) {
        return repository.findById(ticketId).orElseThrow(() -> new TicketException(TICKET_NOT_FOUND));
    }

    private static void validatePeriod(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new TicketException(INVALID_PERIOD);
        }
    }

}

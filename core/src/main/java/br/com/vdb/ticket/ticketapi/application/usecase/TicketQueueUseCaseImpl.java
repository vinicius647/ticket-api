package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Must run inside a transaction: the tickets stay locked from {@link TicketRepositoryPort#lockNextInQueue} until
 * they are saved as IN_PROGRESS.
 */
public class TicketQueueUseCaseImpl implements TicketQueueUseCase {

    private final TicketRepositoryPort repository;
    private final Clock clock;

    public TicketQueueUseCaseImpl(TicketRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public List<Ticket> processNext(int limit) {
        var now = LocalDateTime.now(clock);
        return repository.lockNextInQueue(limit).stream()
                .map(ticket -> {
                    ticket.changeStatus(TicketStatus.IN_PROGRESS, now);
                    return repository.save(ticket);
                })
                .toList();
    }

    @Override
    public PageResult<Ticket> getQueue(int page, int size) {
        return repository.findQueue(page, size);
    }

}

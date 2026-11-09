package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Runs without a surrounding transaction, so each batch commits on its own and no transaction holds millions of
 * row locks.
 */
public class TicketTimeoutUseCaseImpl implements TicketTimeoutUseCase {

    private final TicketRepositoryPort repository;
    private final Clock clock;
    private final int openTicketTimeoutHours;
    private final int batchSize;

    public TicketTimeoutUseCaseImpl(TicketRepositoryPort repository, Clock clock, int openTicketTimeoutHours,
                                    int batchSize) {
        this.repository = repository;
        this.clock = clock;
        this.openTicketTimeoutHours = openTicketTimeoutHours;
        this.batchSize = batchSize;
    }

    @Override
    public int finalizeTickets() {
        var now = LocalDateTime.now(clock);
        var limitDate = now.minusHours(openTicketTimeoutHours);

        int total = 0;
        int changed;
        do {
            changed = repository.timeOutOpenTickets(limitDate, now, batchSize);
            total += changed;
        } while (changed == batchSize);
        return total;
    }

}

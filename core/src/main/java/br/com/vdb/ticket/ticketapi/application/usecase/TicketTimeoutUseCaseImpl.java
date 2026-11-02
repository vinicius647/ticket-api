package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;

import java.time.LocalDateTime;

public class TicketTimeoutUseCaseImpl implements TicketTimeoutUseCase {

    private final TicketRepositoryPort repository;
    private final int openTicketTimeoutHours;

    public TicketTimeoutUseCaseImpl(TicketRepositoryPort repository, int openTicketTimeoutHours) {
        this.repository = repository;
        this.openTicketTimeoutHours = openTicketTimeoutHours;
    }

    @Override
    public int finalizeTickets() {
        LocalDateTime limitDate = LocalDateTime.now().minusHours(openTicketTimeoutHours);
        return repository.updateTimeoutTickets(limitDate, LocalDateTime.now());
    }

}

package br.com.vdb.ticket.ticketapi.config;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class TransactionalTicketTimeoutUseCase implements TicketTimeoutUseCase {

    private final TicketTimeoutUseCase delegate;

    @Transactional
    @Override
    public int finalizeTickets() {
        return delegate.finalizeTickets();
    }

}

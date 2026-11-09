package br.com.vdb.ticket.ticketapi.config;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
public class TransactionalTicketQueueUseCase implements TicketQueueUseCase {

    private final TicketQueueUseCase delegate;

    @Transactional
    @Override
    public List<Ticket> processNext(int limit) {
        return delegate.processNext(limit);
    }

    @Transactional(readOnly = true)
    @Override
    public PageResult<Ticket> getQueue(int page, int size) {
        return delegate.getQueue(page, size);
    }

}

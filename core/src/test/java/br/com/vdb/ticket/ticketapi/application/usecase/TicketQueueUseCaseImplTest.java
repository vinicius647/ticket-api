package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketQueueUseCaseImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 1, 9, 30);

    @Mock
    private TicketRepositoryPort repository;

    private TicketQueueUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new TicketQueueUseCaseImpl(repository, Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    @Test
    void getQueueReturnsTheRepositoryPage() {
        var page = new PageResult<Ticket>(List.of(), 1, 10, 0, 0, false, true);
        when(repository.findQueue(1, 10)).thenReturn(page);

        var queue = useCase.getQueue(1, 10);

        assertThat(queue).isEqualTo(page);
        assertThat(queue.page()).isEqualTo(1);
        assertThat(queue.size()).isEqualTo(10);
        assertThat(queue.content()).isEmpty();
        assertThat(queue.totalElements()).isZero();
        assertThat(queue.totalPages()).isZero();
        assertThat(queue.first()).isFalse();
        assertThat(queue.last()).isTrue();
    }

    @Test
    void processNextMovesTheLockedTicketsToInProgressInQueueOrder() {
        when(repository.lockNextInQueue(2)).thenReturn(List.of(openTicket(7L), openTicket(3L)));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var tickets = useCase.processNext(2);

        assertThat(tickets).extracting(Ticket::getId).containsExactly(7L, 3L);
        assertThat(tickets).extracting(Ticket::getStatus).containsOnly(TicketStatus.IN_PROGRESS);
        assertThat(tickets).extracting(Ticket::getCompletedAt).containsOnlyNulls();
    }

    @Test
    void processNextReturnsNothingWhenTheQueueIsEmpty() {
        when(repository.lockNextInQueue(1)).thenReturn(List.of());

        assertThat(useCase.processNext(1)).isEmpty();
        verify(repository, never()).save(any());
    }

    private static Ticket openTicket(Long id) {
        return new Ticket(id, "Ticket " + id, "user@test.com", "Description", TicketStatus.OPEN, 1,
                NOW.minusHours(1), null, 0L);
    }

}

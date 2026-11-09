package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketTimeoutUseCaseImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 2, 10, 0);
    private static final LocalDateTime LIMIT = NOW.minusHours(24);

    @Mock
    private TicketRepositoryPort repository;

    private TicketTimeoutUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        useCase = new TicketTimeoutUseCaseImpl(repository, clock, 24, 100);
    }

    @Test
    void keepsProcessingBatchesUntilOneIsNotFull() {
        when(repository.timeOutOpenTickets(LIMIT, NOW, 100)).thenReturn(100, 100, 42);

        assertThat(useCase.finalizeTickets()).isEqualTo(242);
        verify(repository, times(3)).timeOutOpenTickets(LIMIT, NOW, 100);
    }

    @Test
    void stopsAfterOneCallWhenNothingIsPending() {
        when(repository.timeOutOpenTickets(LIMIT, NOW, 100)).thenReturn(0);

        assertThat(useCase.finalizeTickets()).isZero();
        verify(repository, times(1)).timeOutOpenTickets(LIMIT, NOW, 100);
    }

}

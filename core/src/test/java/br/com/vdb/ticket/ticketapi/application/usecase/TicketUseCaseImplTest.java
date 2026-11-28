package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_PERIOD;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.START_PROGRESS_THROUGH_QUEUE;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_ID_MANDATORY;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketUseCaseImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 1, 9, 30);

    @Mock
    private TicketRepositoryPort repository;

    private TicketUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        useCase = new TicketUseCaseImpl(repository, clock);
    }

    @Test
    void createTicketUsesTheCallerEmailAndTheClock() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var ticket = useCase.createTicket(new CreateTicketCommand("VPN", "Cannot connect", 5), "user@test.com");

        assertThat(ticket.getUserEmail()).isEqualTo("user@test.com");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void changeStatusSavesTheTransitionWithTheCompletionDate() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticket(TicketStatus.IN_PROGRESS)));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var ticket = useCase.changeStatus(1L, TicketStatus.CLOSED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
        assertThat(ticket.getCompletedAt()).isEqualTo(NOW);
    }

    @Test
    void changeStatusRejectsStartingProgressOutsideTheQueue() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticket(TicketStatus.OPEN)));

        assertThatThrownBy(() -> useCase.changeStatus(1L, TicketStatus.IN_PROGRESS))
                .isInstanceOf(TicketException.class)
                .hasMessage(START_PROGRESS_THROUGH_QUEUE);
        verify(repository, never()).save(any());
    }

    @Test
    void changeStatusFailsForUnknownTickets() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.changeStatus(99L, TicketStatus.CANCELED))
                .isInstanceOf(TicketException.class)
                .hasMessage(TICKET_NOT_FOUND);
    }

    @Test
    void updateTicketRequiresAnId() {
        assertThatThrownBy(() -> useCase.updateTicket(new UpdateTicketCommand(null, "n", "d", null, 1)))
                .isInstanceOf(TicketException.class)
                .hasMessage(TICKET_ID_MANDATORY);
    }

    @Test
    void updateTicketSavesTheChangedFields() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticket(TicketStatus.OPEN)));

        useCase.updateTicket(new UpdateTicketCommand(1L, "New name", null, null, 9));

        var saved = ArgumentCaptor.forClass(Ticket.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("New name");
        assertThat(saved.getValue().getPriority()).isEqualTo(9);
    }

    @Test
    void getTicketsPassesTheFilterThrough() {
        var filter = new TicketFilter(TicketStatus.OPEN, "user@test.com", null, null);

        useCase.getTickets(filter, 2, 50);

        verify(repository).findTickets(filter, 2, 50);
    }

    @Test
    void getTicketsRejectsAnInvertedPeriod() {
        var filter = new TicketFilter(null, null, NOW, NOW.minusDays(1));

        assertThatThrownBy(() -> useCase.getTickets(filter, 0, 20))
                .isInstanceOf(TicketException.class)
                .hasMessage(INVALID_PERIOD);
    }

    @Test
    void getSummaryListsEveryStatusIncludingEmptyOnes() {
        when(repository.countByStatus(null, null))
                .thenReturn(Map.of(TicketStatus.OPEN, 4L, TicketStatus.CLOSED, 2L));

        var summary = useCase.getSummary(null, null);

        assertThat(summary).containsExactly(
                new TicketSummary(TicketStatus.OPEN, 4L),
                new TicketSummary(TicketStatus.IN_PROGRESS, 0L),
                new TicketSummary(TicketStatus.CLOSED, 2L),
                new TicketSummary(TicketStatus.CANCELED, 0L),
                new TicketSummary(TicketStatus.TIMED_OUT, 0L));
    }

    @Test
    void changeStatusCancelsAnOpenTicket() {
        when(repository.findById(1L)).thenReturn(Optional.of(ticket(TicketStatus.OPEN)));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var ticket = useCase.changeStatus(1L, TicketStatus.CANCELED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CANCELED);
        assertThat(ticket.getCompletedAt()).isEqualTo(NOW);
    }

    @Test
    void getSummaryAcceptsOpenEndedAndClosedPeriods() {
        var start = NOW.minusDays(7);

        useCase.getSummary(start, null);
        useCase.getSummary(start, NOW);
        useCase.getSummary(NOW, NOW);

        verify(repository).countByStatus(start, null);
        verify(repository).countByStatus(start, NOW);
        verify(repository).countByStatus(NOW, NOW);
    }

    @Test
    void getSummaryRejectsAnInvertedPeriod() {
        assertThatThrownBy(() -> useCase.getSummary(NOW, NOW.minusSeconds(1)))
                .isInstanceOf(TicketException.class)
                .hasMessage(INVALID_PERIOD);
        verify(repository, never()).countByStatus(any(), any());
    }

    private static Ticket ticket(TicketStatus status) {
        return new Ticket(1L, "VPN", "user@test.com", "Cannot connect", status, 5,
                LocalDateTime.ofInstant(Instant.parse("2026-03-01T08:00:00Z"), ZoneOffset.UTC), null, 0L);
    }

}

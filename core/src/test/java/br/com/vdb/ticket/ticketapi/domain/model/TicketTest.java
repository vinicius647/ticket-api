package br.com.vdb.ticket.ticketapi.domain.model;

import br.com.vdb.ticket.ticketapi.domain.exception.InvalidStatusChangeException;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.CHANGE_STATUS_NOT_ALLOWED;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_CANNOT_UPDATED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 10, 12, 0);

    @Test
    void createStartsOpenWithoutIdOrCompletionDate() {
        var ticket = Ticket.create("Printer", "user@test.com", "Out of paper", 3, NOW);

        assertThat(ticket.getId()).isNull();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getCreatedAt()).isEqualTo(NOW);
        assertThat(ticket.getCompletedAt()).isNull();
        assertThat(ticket.getUserEmail()).isEqualTo("user@test.com");
        assertThat(ticket.getPriority()).isEqualTo(3);
    }

    @Test
    void changingToInProgressKeepsTheTicketActive() {
        var ticket = Ticket.create("Printer", "user@test.com", "Out of paper", 3, NOW);

        ticket.changeStatus(TicketStatus.IN_PROGRESS, NOW.plusMinutes(5));

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getCompletedAt()).isNull();
    }

    @Test
    void changingToAFinalStatusSetsTheCompletionDate() {
        var ticket = inProgress();

        ticket.changeStatus(TicketStatus.CLOSED, NOW.plusHours(1));

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
        assertThat(ticket.getCompletedAt()).isEqualTo(NOW.plusHours(1));
    }

    @Test
    void rejectsTransitionsThatAreNotAllowed() {
        var ticket = Ticket.create("Printer", "user@test.com", "Out of paper", 3, NOW);

        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED, NOW))
                .isInstanceOf(InvalidStatusChangeException.class)
                .hasMessage("Invalid status change from OPEN to CLOSED");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void completedTicketsCannotChange() {
        var ticket = inProgress();
        ticket.changeStatus(TicketStatus.CANCELED, NOW);

        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED, NOW))
                .isInstanceOf(TicketException.class)
                .hasMessage(TICKET_CANNOT_UPDATED);
        assertThatThrownBy(() -> ticket.update("New name", null, null, null))
                .isInstanceOf(TicketException.class)
                .hasMessage(TICKET_CANNOT_UPDATED);
    }

    @Test
    void updateAppliesOnlyNonNullValues() {
        var ticket = Ticket.create("Printer", "user@test.com", "Out of paper", 3, NOW);

        ticket.update(null, "Toner is empty", TicketStatus.OPEN, 7);

        assertThat(ticket.getName()).isEqualTo("Printer");
        assertThat(ticket.getDescription()).isEqualTo("Toner is empty");
        assertThat(ticket.getPriority()).isEqualTo(7);
    }

    @Test
    void updateRejectsStatusChanges() {
        var ticket = Ticket.create("Printer", "user@test.com", "Out of paper", 3, NOW);

        assertThatThrownBy(() -> ticket.update(null, null, TicketStatus.CANCELED, null))
                .isInstanceOf(TicketException.class)
                .hasMessage(CHANGE_STATUS_NOT_ALLOWED);
    }

    @Test
    void updateKeepsThePriorityWhenItIsNotSent() {
        var ticket = inProgress();

        ticket.update("Printer 2", null, null, null);

        assertThat(ticket.getName()).isEqualTo("Printer 2");
        assertThat(ticket.getDescription()).isEqualTo("Out of paper");
        assertThat(ticket.getPriority()).isEqualTo(3);
        assertThat(ticket.getVersion()).isEqualTo(1L);
    }

    @Test
    void ticketsAreEqualWhenTheyHaveTheSameId() {
        var ticket = inProgress();
        var sameId = new Ticket(1L, "Other", "other@test.com", "Other", TicketStatus.OPEN, 1, NOW, null, 0L);
        var otherId = new Ticket(2L, "Printer", "user@test.com", "Out of paper", TicketStatus.IN_PROGRESS, 3, NOW,
                null, 1L);

        assertThat(ticket).isEqualTo(ticket);
        assertThat(ticket).isEqualTo(sameId);
        assertThat(ticket).hasSameHashCodeAs(sameId);
        assertThat(ticket).isNotEqualTo(otherId);
        assertThat(ticket).isNotEqualTo(null);
        assertThat(ticket).isNotEqualTo("Printer");
    }

    private static Ticket inProgress() {
        return new Ticket(1L, "Printer", "user@test.com", "Out of paper", TicketStatus.IN_PROGRESS, 3, NOW,
                null, 1L);
    }

}

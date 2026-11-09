package br.com.vdb.ticket.ticketapi.domain.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class TicketStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed: {2}")
    @CsvSource({
            "OPEN, IN_PROGRESS, true",
            "OPEN, CANCELED, true",
            "OPEN, CLOSED, false",
            "OPEN, TIMED_OUT, false",
            "OPEN, OPEN, false",
            "IN_PROGRESS, CLOSED, true",
            "IN_PROGRESS, TIMED_OUT, true",
            "IN_PROGRESS, CANCELED, true",
            "IN_PROGRESS, OPEN, false",
            "IN_PROGRESS, IN_PROGRESS, false"
    })
    void allowsOnlyTheDocumentedTransitions(TicketStatus from, TicketStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"CLOSED", "CANCELED", "TIMED_OUT"})
    void finalStatusesAreFinalAndCannotChange(TicketStatus status) {
        assertThat(status.isFinal()).isTrue();
        for (var target : TicketStatus.values()) {
            assertThat(status.canTransitionTo(target)).isFalse();
        }
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"OPEN", "IN_PROGRESS"})
    void activeStatusesAreNotFinal(TicketStatus status) {
        assertThat(status.isFinal()).isFalse();
    }

}

package br.com.vdb.ticket.ticketapi;

import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs in the dev profile, on H2.
 */
@SpringBootTest
class TicketApiApplicationTests {

    @Autowired
    private TicketUseCase ticketUseCase;

    @Autowired
    private TicketQueueUseCase ticketQueueUseCase;

    @Test
    void contextLoads() {
    }

    @Test
    void processingQueueWorksOnH2() {
        var low = ticketUseCase.createTicket(new CreateTicketCommand("low", "description", 1), "user@test.com");
        var high = ticketUseCase.createTicket(new CreateTicketCommand("high", "description", 9), "user@test.com");

        var taken = ticketQueueUseCase.processNext(1);

        assertThat(taken).extracting(Ticket::getId).containsExactly(high.getId());
        assertThat(ticketUseCase.getTicketById(high.getId()).getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticketUseCase.getTicketById(low.getId()).getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void updateKeepsTheFieldsThatAreNotSent() {
        var ticket = ticketUseCase.createTicket(new CreateTicketCommand("vpn", "description", 1), "user@test.com");

        ticketUseCase.updateTicket(new UpdateTicketCommand(ticket.getId(), "vpn renamed", null, null, 4));

        var updated = ticketUseCase.getTicketById(ticket.getId());
        assertThat(updated.getName()).isEqualTo("vpn renamed");
        assertThat(updated.getDescription()).isEqualTo("description");
        assertThat(updated.getPriority()).isEqualTo(4);
        assertThat(updated.getVersion()).isEqualTo(ticket.getVersion() + 1);
    }

}

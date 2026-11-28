package br.com.vdb.ticket.ticketapi.domain.exception;

import org.junit.jupiter.api.Test;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.AUTHENTICATION_FAILED;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_CREDENTIAL;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_TOKEN;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_CONCURRENTLY_MODIFIED;
import static org.assertj.core.api.Assertions.assertThat;

class DomainExceptionsTest {

    @Test
    void authenticationExceptionsKeepTheirMessage() {
        assertThat(new CredentialException(INVALID_CREDENTIAL)).hasMessage(INVALID_CREDENTIAL);
        assertThat(new AuthenticationException(AUTHENTICATION_FAILED)).hasMessage(AUTHENTICATION_FAILED);
        assertThat(new ParsingTokenException(INVALID_TOKEN)).hasMessage(INVALID_TOKEN);
    }

    @Test
    void concurrentUpdateExplainsTheConflictAndKeepsTheCause() {
        var cause = new IllegalStateException("stale version");

        var exception = new ConcurrentTicketUpdateException(cause);

        assertThat(exception).hasMessage(TICKET_CONCURRENTLY_MODIFIED).hasCause(cause);
    }

}

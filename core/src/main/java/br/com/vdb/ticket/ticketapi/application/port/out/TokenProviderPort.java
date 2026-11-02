package br.com.vdb.ticket.ticketapi.application.port.out;

import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;

public interface TokenProviderPort {

    AuthToken getToken(String username, String password);
}

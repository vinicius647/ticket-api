package br.com.vdb.ticket.ticketapi.application.port.in;

import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;

public interface AuthenticationUseCase {

    AuthToken getToken(String username, String password);
}

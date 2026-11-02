package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TokenProviderPort;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;

public class AuthenticationUseCaseImpl implements AuthenticationUseCase {

    private final TokenProviderPort tokenProvider;

    public AuthenticationUseCaseImpl(TokenProviderPort tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    public AuthToken getToken(String username, String password) {
        return tokenProvider.getToken(username, password);
    }
}

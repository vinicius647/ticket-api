package br.com.vdb.ticket.ticketapi.config;

import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.application.port.out.TokenProviderPort;
import br.com.vdb.ticket.ticketapi.application.usecase.AuthenticationUseCaseImpl;
import br.com.vdb.ticket.ticketapi.application.usecase.TicketUseCaseImpl;
import br.com.vdb.ticket.ticketapi.application.usecase.TicketTimeoutUseCaseImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The core module knows nothing about Spring, so its services are wired here and wrapped in transactions.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public TicketUseCase ticketUseCase(TicketRepositoryPort repository) {
        return new TransactionalTicketUseCase(new TicketUseCaseImpl(repository));
    }

    @Bean
    public TicketTimeoutUseCase ticketTimeoutUseCase(TicketRepositoryPort repository,
                                                     @Value("${ticket.open-ticket-timeout-hours}") int openTicketTimeoutHours) {
        return new TransactionalTicketTimeoutUseCase(new TicketTimeoutUseCaseImpl(repository, openTicketTimeoutHours));
    }

    @Bean
    public AuthenticationUseCase authenticationUseCase(TokenProviderPort tokenProvider) {
        return new AuthenticationUseCaseImpl(tokenProvider);
    }

}

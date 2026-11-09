package br.com.vdb.ticket.ticketapi.config;

import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.application.port.out.TokenProviderPort;
import br.com.vdb.ticket.ticketapi.application.usecase.AuthenticationUseCaseImpl;
import br.com.vdb.ticket.ticketapi.application.usecase.TicketQueueUseCaseImpl;
import br.com.vdb.ticket.ticketapi.application.usecase.TicketTimeoutUseCaseImpl;
import br.com.vdb.ticket.ticketapi.application.usecase.TicketUseCaseImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * The core module knows nothing about Spring, so its services are wired here and wrapped in transactions.
 */
@Configuration
public class UseCaseConfig {

    /**
     * Every date the application stores or compares comes from this clock, so they all share one time zone.
     */
    @Bean
    public Clock clock(@Value("${ticket.time-zone}") ZoneId zoneId) {
        return Clock.system(zoneId);
    }

    @Bean
    public TicketUseCase ticketUseCase(TicketRepositoryPort repository, Clock clock) {
        return new TransactionalTicketUseCase(new TicketUseCaseImpl(repository, clock));
    }

    @Bean
    public TicketQueueUseCase ticketQueueUseCase(TicketRepositoryPort repository, Clock clock) {
        return new TransactionalTicketQueueUseCase(new TicketQueueUseCaseImpl(repository, clock));
    }

    /**
     * Not wrapped in a transaction: each batch commits on its own (see TicketTimeoutUseCaseImpl).
     */
    @Bean
    public TicketTimeoutUseCase ticketTimeoutUseCase(TicketRepositoryPort repository, Clock clock,
                                                     @Value("${ticket.open-ticket-timeout-hours}") int openTicketTimeoutHours,
                                                     @Value("${ticket.timeout-batch-size}") int batchSize) {
        return new TicketTimeoutUseCaseImpl(repository, clock, openTicketTimeoutHours, batchSize);
    }

    @Bean
    public AuthenticationUseCase authenticationUseCase(TokenProviderPort tokenProvider) {
        return new AuthenticationUseCaseImpl(tokenProvider);
    }

}

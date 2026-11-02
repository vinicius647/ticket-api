package br.com.vdb.ticket.ticketapi.adapter.in.scheduler;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class TicketScheduler {

    private final TicketTimeoutUseCase ticketTimeoutUseCase;

    @Scheduled(fixedRateString = "${ticket.check-ticket-timeout-interval-minutes}",
            timeUnit = java.util.concurrent.TimeUnit.MINUTES)
    @SchedulerLock(name = "checkOpenTicketsTimeout", lockAtMostFor = "4m", lockAtLeastFor = "1m")
    public void checkOpenTicketsTimeout() {
        log.info("Starting scheduled task to check for open tickets timeout");
        var count = ticketTimeoutUseCase.finalizeTickets();
        log.info("Finished scheduled task to check for open tickets timeout. Finalized {} tickets", count);
    }

}

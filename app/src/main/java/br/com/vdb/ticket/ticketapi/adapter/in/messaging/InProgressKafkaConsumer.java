package br.com.vdb.ticket.ticketapi.adapter.in.messaging;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "ticket.kafka.enabled", havingValue = "true")
public class InProgressKafkaConsumer {

    private final TicketUseCase ticketUseCase;
    private final ObjectMapper objectMapper;

    /**
     * Moves the ticket to IN_PROGRESS. Messages that cannot be applied are logged and skipped, since retrying
     * them would not change the outcome.
     *
     * @param message the incoming JSON message containing the ticket id
     */
    @KafkaListener(concurrency = "3", topics = "${ticket.kafka.in-progress-topic}")
    public void processMessage(String message) {
        log.info("Processing kafka message: {}", message);
        try {
            var ticketId = objectMapper.readValue(message, InProgressMessage.class).ticketId();
            if (ticketId == null || !ticketUseCase.startProgress(ticketId)) {
                log.error("Kafka message could not be applied: {}", message);
            }
        } catch (JacksonException | TicketException ex) {
            log.error("Error processing kafka message: {}", message, ex);
        }
    }

    private record InProgressMessage(Long ticketId) {
    }
}

package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real controller, with its Resilience4j aspects, allowing a single request at a time.
 */
@SpringBootTest(properties = "resilience4j.bulkhead.instances.tickets.max-concurrent-calls=1")
@AutoConfigureMockMvc
class TicketControllerBulkheadTest {

    private static final PageResult<Ticket> EMPTY_PAGE = new PageResult<>(List.of(), 0, 20, 0, 0, true, true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketQueueUseCase ticketQueueUseCase;

    @Test
    void rejectsRequestsOverTheConcurrencyLimitWith503() throws Exception {
        var running = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        when(ticketQueueUseCase.getQueue(anyInt(), anyInt())).thenAnswer(invocation -> {
            running.countDown();
            assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
            return EMPTY_PAGE;
        });

        try (var executor = Executors.newSingleThreadExecutor()) {
            var slowRequest = executor.submit(() -> mockMvc.perform(get("/tickets/queue").with(jwt()))
                    .andReturn().getResponse().getStatus());
            assertThat(running.await(10, TimeUnit.SECONDS)).isTrue();

            mockMvc.perform(get("/tickets/summary").with(jwt()))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(header().string(HttpHeaders.RETRY_AFTER, "1"))
                    .andExpect(jsonPath("$.title").value("ServiceBusyException"));

            release.countDown();
            assertThat(slowRequest.get(10, TimeUnit.SECONDS)).isEqualTo(200);
        }

        // The slot is released once the slow request finishes
        mockMvc.perform(get("/tickets/summary").with(jwt())).andExpect(status().isOk());
    }

}

package br.com.vdb.ticket.ticketapi.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real controller, with its Resilience4j aspects, on H2. The limit is 3 requests per hour so the test
 * can't cross into a new period.
 */
@SpringBootTest(properties = {
        "resilience4j.ratelimiter.instances.tickets.limit-for-period=3",
        "resilience4j.ratelimiter.instances.tickets.limit-refresh-period=1h"
})
@AutoConfigureMockMvc
class TicketControllerRateLimiterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsRequestsOverTheLimitWith429() throws Exception {
        mockMvc.perform(get("/tickets").with(jwt())).andExpect(status().isOk());
        mockMvc.perform(get("/tickets/summary").with(jwt())).andExpect(status().isOk());
        mockMvc.perform(get("/tickets/queue").with(jwt())).andExpect(status().isOk());

        mockMvc.perform(get("/tickets").with(jwt()))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "1"))
                .andExpect(jsonPath("$.title").value("TooManyRequestsException"));
    }

}

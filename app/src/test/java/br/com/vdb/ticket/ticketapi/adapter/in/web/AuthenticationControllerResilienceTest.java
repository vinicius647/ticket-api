package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real controller, with its Resilience4j aspects: 3 logins per hour and one at a time. The rate limiter
 * runs before the bulkhead, so a login rejected by the bulkhead still uses up a permit.
 */
@SpringBootTest(properties = {
        "resilience4j.ratelimiter.instances.auth.limit-for-period=3",
        "resilience4j.ratelimiter.instances.auth.limit-refresh-period=1h",
        "resilience4j.bulkhead.instances.auth.max-concurrent-calls=1"
})
@AutoConfigureMockMvc
class AuthenticationControllerResilienceTest {

    private static final AuthToken TOKEN = new AuthToken("access", "refresh", "Bearer", 300L);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationUseCase authenticationUseCase;

    @Test
    void limitsConcurrentAndRepeatedLogins() throws Exception {
        var running = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        when(authenticationUseCase.getToken(anyString(), anyString())).thenAnswer(invocation -> {
            if ("slow".equals(invocation.getArgument(0))) {
                running.countDown();
                assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
            }
            return TOKEN;
        });

        try (var executor = Executors.newSingleThreadExecutor()) {
            var slowLogin = executor.submit(() -> mockMvc.perform(login("slow")).andReturn().getResponse().getStatus());
            assertThat(running.await(10, TimeUnit.SECONDS)).isTrue();

            mockMvc.perform(login("user"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.title").value("ServiceBusyException"));

            release.countDown();
            assertThat(slowLogin.get(10, TimeUnit.SECONDS)).isEqualTo(200);
        }

        mockMvc.perform(login("user")).andExpect(status().isOk());
        mockMvc.perform(login("user"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.title").value("TooManyRequestsException"));

        // The ticket endpoints have their own limits
        mockMvc.perform(get("/tickets/summary").with(jwt())).andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder login(String username) {
        return post("/auth/token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"password\": \"secret\"}");
    }

}

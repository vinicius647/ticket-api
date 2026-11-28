package br.com.vdb.ticket.ticketapi.adapter.out.keycloak;

import br.com.vdb.ticket.ticketapi.domain.exception.AuthenticationException;
import br.com.vdb.ticket.ticketapi.domain.exception.CredentialException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Uses the retry settings from application.yml, with shorter waits, against a mocked Keycloak.
 */
@SpringBootTest(properties = "resilience4j.retry.instances.keycloak.wait-duration=1ms")
class KeycloakTokenAdapterTest {

    private static final String TOKEN_JSON = """
            {"access_token": "access", "refresh_token": "refresh", "token_type": "Bearer", "expires_in": 300}
            """;

    @Autowired
    private KeycloakTokenAdapter adapter;

    @Autowired
    @Qualifier("keycloakRestTemplate")
    private RestTemplate restTemplate;

    @Value("${token.url}")
    private String tokenUrl;

    private MockRestServiceServer keycloak;

    @BeforeEach
    void setUp() {
        keycloak = MockRestServiceServer.bindTo(restTemplate).build();
    }

    @Test
    void retriesServerErrorsUntilKeycloakAnswers() {
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withServiceUnavailable());
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withServerError());
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withSuccess(TOKEN_JSON, MediaType.APPLICATION_JSON));

        var token = adapter.getToken("user", "password");

        assertThat(token.accessToken()).isEqualTo("access");
        keycloak.verify();
    }

    @Test
    void retriesConnectionErrorsAndTimeouts() {
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withException(new IOException("Connection refused")));
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withException(new SocketTimeoutException("Read timed out")));
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withSuccess(TOKEN_JSON, MediaType.APPLICATION_JSON));

        assertThat(adapter.getToken("user", "password").accessToken()).isEqualTo("access");
        keycloak.verify();
    }

    @Test
    void givesUpAfterThreeAttempts() {
        keycloak.expect(times(3), requestTo(tokenUrl)).andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> adapter.getToken("user", "password")).isInstanceOf(AuthenticationException.class);
        keycloak.verify();
    }

    @Test
    void doesNotRetryInvalidCredentials() {
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> adapter.getToken("user", "wrong")).isInstanceOf(CredentialException.class);
        keycloak.verify();
    }

    @Test
    void failsWhenKeycloakAnswersWithoutABody() {
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withSuccess());

        assertThatThrownBy(() -> adapter.getToken("user", "password")).isInstanceOf(AuthenticationException.class);
        keycloak.verify();
    }

    @Test
    void doesNotRetryOtherClientErrors() {
        keycloak.expect(once(), requestTo(tokenUrl)).andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> adapter.getToken("user", "password")).isInstanceOf(AuthenticationException.class);
        keycloak.verify();
    }

}

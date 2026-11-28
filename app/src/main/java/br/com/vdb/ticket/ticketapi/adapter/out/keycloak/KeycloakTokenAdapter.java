package br.com.vdb.ticket.ticketapi.adapter.out.keycloak;

import br.com.vdb.ticket.ticketapi.application.port.out.TokenProviderPort;
import br.com.vdb.ticket.ticketapi.domain.exception.AuthenticationException;
import br.com.vdb.ticket.ticketapi.domain.exception.CredentialException;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.AUTHENTICATION_FAILED;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_CREDENTIAL;

/**
 * Gets tokens from the Keycloak token endpoint. Transient failures (5xx responses, timeouts and connection errors)
 * are retried by the "keycloak" Resilience4j retry; client errors such as invalid credentials fail at once.
 */
@Slf4j
@Component
public class KeycloakTokenAdapter implements TokenProviderPort {

    static final String RETRY_NAME = "keycloak";

    private final RestTemplate restTemplate;
    private final Retry retry;
    private final String tokenServiceUrl;
    private final String clientId;
    private final String grantType;

    public KeycloakTokenAdapter(@Qualifier("keycloakRestTemplate") RestTemplate restTemplate,
                                RetryRegistry retryRegistry,
                                @Value("${token.url}") String tokenServiceUrl,
                                @Value("${token.client-id}") String clientId,
                                @Value("${token.grant-type}") String grantType) {
        this.restTemplate = restTemplate;
        this.retry = retryRegistry.retry(RETRY_NAME);
        this.tokenServiceUrl = tokenServiceUrl;
        this.clientId = clientId;
        this.grantType = grantType;
        retry.getEventPublisher().onRetry(event -> log.warn("Keycloak token request failed, retry {}: {}",
                event.getNumberOfRetryAttempts(), String.valueOf(event.getLastThrowable())));
    }

    @Override
    public AuthToken getToken(String username, String password) {

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_id", clientId);
        body.add("grant_type", grantType);
        body.add("username", username);
        body.add("password", password);

        var request = new HttpEntity<>(body, headers);

        try {
            var response = retry.executeSupplier(
                    () -> restTemplate.postForObject(tokenServiceUrl, request, KeycloakTokenResponse.class));
            if (response == null) {
                throw new AuthenticationException(AUTHENTICATION_FAILED);
            }
            return new AuthToken(response.accessToken(), response.refreshToken(), response.tokenType(), response.expiresIn());
        } catch (HttpClientErrorException.Unauthorized ex) {
            log.error("Unauthorized access when trying to get token for user: {}", username);
            throw new CredentialException(INVALID_CREDENTIAL);
        } catch (Exception ex) {
            log.error("An error occurred while trying to get token for user: {}", username, ex);
            throw new AuthenticationException(AUTHENTICATION_FAILED);
        }
    }

}

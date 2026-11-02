package br.com.vdb.ticket.ticketapi.adapter.out.keycloak;

import br.com.vdb.ticket.ticketapi.application.port.out.TokenProviderPort;
import br.com.vdb.ticket.ticketapi.domain.exception.AuthenticationException;
import br.com.vdb.ticket.ticketapi.domain.exception.CredentialException;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;
import lombok.extern.slf4j.Slf4j;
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

@Slf4j
@Component
public class KeycloakTokenAdapter implements TokenProviderPort {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${token.url}")
    private String tokenServiceUrl;
    @Value("${token.client-id}")
    private String clientId;
    @Value("${token.grant-type}")
    private String grantType;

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
            var response = restTemplate.postForObject(tokenServiceUrl, request, KeycloakTokenResponse.class);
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

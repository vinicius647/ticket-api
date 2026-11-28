package br.com.vdb.ticket.ticketapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class KeycloakClientConfig {

    /**
     * HTTP client for the Keycloak token endpoint. The timeouts keep a slow Keycloak from holding request threads,
     * and turn a hung call into a ResourceAccessException that the "keycloak" retry can handle.
     */
    @Bean
    public RestTemplate keycloakRestTemplate(@Value("${token.connect-timeout}") Duration connectTimeout,
                                             @Value("${token.read-timeout}") Duration readTimeout) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        return new RestTemplate(requestFactory);
    }

}

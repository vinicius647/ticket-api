package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import br.com.vdb.ticket.ticketapi.config.SecurityConfig;
import br.com.vdb.ticket.ticketapi.domain.exception.AuthenticationException;
import br.com.vdb.ticket.ticketapi.domain.exception.CredentialException;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.AUTHENTICATION_FAILED;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_CREDENTIAL;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthenticationController.class)
@Import(SecurityConfig.class)
class AuthenticationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationUseCase authenticationUseCase;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsTheTokenWithoutRequiringOne() throws Exception {
        when(authenticationUseCase.getToken("user", "secret"))
                .thenReturn(new AuthToken("access", "refresh", "Bearer", 300L));

        mockMvc.perform(login("{\"username\": \"user\", \"password\": \"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").value("access"))
                .andExpect(jsonPath("$.refresh_token").value("refresh"))
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.expires_in").value(300));
    }

    @Test
    void invalidCredentialsReturnUnauthorized() throws Exception {
        when(authenticationUseCase.getToken("user", "wrong")).thenThrow(new CredentialException(INVALID_CREDENTIAL));

        mockMvc.perform(login("{\"username\": \"user\", \"password\": \"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("CredentialsException"))
                .andExpect(jsonPath("$.message").value(INVALID_CREDENTIAL));
    }

    @Test
    void keycloakFailuresReturnInternalServerError() throws Exception {
        when(authenticationUseCase.getToken("user", "secret"))
                .thenThrow(new AuthenticationException(AUTHENTICATION_FAILED));

        mockMvc.perform(login("{\"username\": \"user\", \"password\": \"secret\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("AuthenticationException"));
    }

    @Test
    void validatesTheBody() throws Exception {
        mockMvc.perform(login("{\"username\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        verifyNoInteractions(authenticationUseCase);
    }

    private static MockHttpServletRequestBuilder login(String body) {
        return post("/auth/token").contentType(MediaType.APPLICATION_JSON).content(body);
    }

}

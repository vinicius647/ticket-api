package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.security.TokenRequestDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.security.TokenResponseDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.mapper.TicketWebMapper;
import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Uses its own "auth" rate limiter and bulkhead, much stricter than the ticket endpoints, to slow down repeated
 * password guessing and keep a flood of logins from tying up threads while Keycloak answers.
 */
@Tag(name = "Authentication")
@RateLimiter(name = AuthenticationController.RESILIENCE_NAME)
@Bulkhead(name = AuthenticationController.RESILIENCE_NAME)
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthenticationController {

    static final String RESILIENCE_NAME = "auth";
    private static final TicketWebMapper mapper = TicketWebMapper.INSTANCE;

    private final AuthenticationUseCase authenticationUseCase;

    @Operation(summary = "Exchange a username and password for an access token")
    @PostMapping("/token")
    public ResponseEntity<TokenResponseDto> token(@RequestBody @Valid TokenRequestDto request) {
        var token = authenticationUseCase.getToken(request.username(), request.password());
        return ResponseEntity.ok(mapper.toTokenResponseDto(token));
    }

}

package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.security.TokenRequestDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.security.TokenResponseDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.mapper.TicketWebMapper;
import br.com.vdb.ticket.ticketapi.application.port.in.AuthenticationUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication")
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthenticationController {

    private static final TicketWebMapper mapper = TicketWebMapper.INSTANCE;

    private final AuthenticationUseCase authenticationUseCase;

    @Operation(summary = "Exchange a username and password for an access token")
    @PostMapping("/token")
    public ResponseEntity<TokenResponseDto> token(@RequestBody @Valid TokenRequestDto request) {
        var token = authenticationUseCase.getToken(request.username(), request.password());
        return ResponseEntity.ok(mapper.toTokenResponseDto(token));
    }

}

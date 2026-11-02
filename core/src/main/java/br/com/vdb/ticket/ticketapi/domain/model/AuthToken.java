package br.com.vdb.ticket.ticketapi.domain.model;

public record AuthToken(
        String accessToken,
        String refreshToken,
        String tokenType,
        Long expiresIn
) {
}

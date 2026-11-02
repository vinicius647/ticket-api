package br.com.vdb.ticket.ticketapi.adapter.in.web.dto.security;

import jakarta.validation.constraints.NotBlank;

public record TokenRequestDto(
        @NotBlank
        String username,
        @NotBlank
        String password) {
}

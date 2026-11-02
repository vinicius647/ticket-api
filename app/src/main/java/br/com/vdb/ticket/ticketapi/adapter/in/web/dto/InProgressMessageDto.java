package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;

public record InProgressMessageDto(
        @NotNull
        Long ticketId
) {
}

package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusDto(
        @NotNull
        Long ticketId,
        @NotNull
        TicketStatus newStatus) {
}

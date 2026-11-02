package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

import java.time.LocalDateTime;

public record TicketResponseDto(
        Long id,
        String name,
        String userEmail,
        String description,
        TicketStatus status,
        Integer priority,
        LocalDateTime createdAt,
        LocalDateTime completedAt
) {
}

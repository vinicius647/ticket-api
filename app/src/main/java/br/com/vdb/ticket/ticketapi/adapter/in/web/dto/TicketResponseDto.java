package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record TicketResponseDto(
        Long id,
        String name,
        String userEmail,
        String description,
        TicketStatus status,
        Integer priority,
        @JsonFormat(pattern = DATE_TIME_PATTERN)
        LocalDateTime createdAt,
        @JsonFormat(pattern = DATE_TIME_PATTERN)
        LocalDateTime completedAt
) {
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";
}

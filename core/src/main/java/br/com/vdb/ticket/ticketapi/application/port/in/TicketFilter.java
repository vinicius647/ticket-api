package br.com.vdb.ticket.ticketapi.application.port.in;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

import java.time.LocalDateTime;

/**
 * Optional criteria for listing tickets. Null values are ignored, and the dates filter on the creation date.
 */
public record TicketFilter(TicketStatus status, String userEmail, LocalDateTime startDate, LocalDateTime endDate) {
}

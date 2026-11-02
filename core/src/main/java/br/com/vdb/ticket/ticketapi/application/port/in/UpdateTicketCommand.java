package br.com.vdb.ticket.ticketapi.application.port.in;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

public record UpdateTicketCommand(Long id, String name, String description, TicketStatus status, Integer priority) {
}

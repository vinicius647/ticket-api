package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;

public record Summary(TicketStatus status, Long count) {
}

package br.com.vdb.ticket.ticketapi.application.port.in;

public record CreateTicketCommand(String name, String description, Integer priority) {
}

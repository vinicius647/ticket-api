package br.com.vdb.ticket.ticketapi.domain.constants;

public class TicketConstant {

    private TicketConstant() {
    }

    public static final String TICKET_NOT_FOUND = "Ticket not found";
    public static final String TICKET_CANNOT_UPDATED = "Completed tickets cannot be updated.";
    public static final String TICKET_ID_MANDATORY = "Ticket ID is mandatory for update.";
    public static final String INVALID_TOKEN = "Invalid token.";
    public static final String CHANGE_STATUS_NOT_ALLOWED = "Change status is not allowed.";
    public static final String INVALID_CREDENTIAL = "Invalid username or password.";
    public static final String AUTHENTICATION_FAILED = "Failed to authenticate user.";
    public static final String INVALID_STATUS_CHANGE = "Invalid status change from %s to %s";


}

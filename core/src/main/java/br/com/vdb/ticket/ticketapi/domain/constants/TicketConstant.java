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
    public static final String START_PROGRESS_THROUGH_QUEUE =
            "Tickets move to IN_PROGRESS only through the processing queue (POST /tickets/queue/next).";
    public static final String TICKET_CONCURRENTLY_MODIFIED =
            "The ticket was changed by another request. Reload it and try again.";
    public static final String INVALID_PERIOD = "startDate must be before or equal to endDate.";
    public static final String TOO_MANY_REQUESTS = "Too many requests. Wait a moment and try again.";
    public static final String SERVICE_BUSY = "The service is handling too many requests. Try again shortly.";


}

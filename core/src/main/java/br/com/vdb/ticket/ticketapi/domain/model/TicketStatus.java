package br.com.vdb.ticket.ticketapi.domain.model;

public enum TicketStatus {

    OPEN,
    IN_PROGRESS,
    CLOSED,
    CANCELED,
    TIMED_OUT;

    /**
     * Transitions a client may request. OPEN to IN_PROGRESS is only allowed through the processing queue, and OPEN
     * to TIMED_OUT only through the timeout job.
     */
    public boolean canTransitionTo(TicketStatus newStatus) {
        return switch (this) {
            case OPEN -> newStatus == IN_PROGRESS || newStatus == CANCELED;
            case IN_PROGRESS -> newStatus == CLOSED || newStatus == TIMED_OUT || newStatus == CANCELED;
            default -> false;
        };
    }

    public boolean isFinal() {
        return this == CLOSED || this == CANCELED || this == TIMED_OUT;
    }

}

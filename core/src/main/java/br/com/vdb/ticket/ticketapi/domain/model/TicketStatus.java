package br.com.vdb.ticket.ticketapi.domain.model;

public enum TicketStatus {

    OPEN,
    IN_PROGRESS,
    TIME_OUT,
    CANCELLED,
    CLOSED;

    public boolean canTransitionTo(TicketStatus newStatus) {
        return switch (this) {
            case OPEN -> newStatus == IN_PROGRESS || newStatus == CANCELLED;
            case IN_PROGRESS -> newStatus == TIME_OUT || newStatus == CANCELLED || newStatus == CLOSED;
            default -> false;
        };
    }

    public boolean isFinal() {
        return this == CLOSED || this == CANCELLED || this == TIME_OUT;
    }

}

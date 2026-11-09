package br.com.vdb.ticket.ticketapi.domain.model;

import br.com.vdb.ticket.ticketapi.domain.exception.InvalidStatusChangeException;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;

import java.time.LocalDateTime;
import java.util.Objects;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.CHANGE_STATUS_NOT_ALLOWED;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_CANNOT_UPDATED;

public class Ticket {

    private final Long id;
    private String name;
    private final String userEmail;
    private String description;
    private TicketStatus status;
    private Integer priority;
    private final LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private final Long version;

    public Ticket(Long id, String name, String userEmail, String description, TicketStatus status, Integer priority,
                  LocalDateTime createdAt, LocalDateTime completedAt, Long version) {
        this.id = id;
        this.name = name;
        this.userEmail = userEmail;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
        this.version = version;
    }

    /**
     * New tickets always start as OPEN and have no id until they are persisted.
     */
    public static Ticket create(String name, String userEmail, String description, Integer priority,
                                LocalDateTime now) {
        return new Ticket(null, name, userEmail, description, TicketStatus.OPEN, priority, now, null, null);
    }

    /**
     * Applies the non-null values to this ticket. For changing the status, use {@link #changeStatus}.
     */
    public void update(String newName, String newDescription, TicketStatus requestedStatus, Integer newPriority) {
        assertNotCompleted();

        if (requestedStatus != null && status != requestedStatus) {
            throw new TicketException(CHANGE_STATUS_NOT_ALLOWED);
        }

        if (newName != null) {
            name = newName;
        }
        if (newDescription != null) {
            description = newDescription;
        }
        if (newPriority != null) {
            priority = newPriority;
        }
    }

    /**
     * Applies one of the transitions allowed by {@link TicketStatus#canTransitionTo} and sets the completion date
     * when the new status is final.
     */
    public void changeStatus(TicketStatus newStatus, LocalDateTime now) {
        assertNotCompleted();

        if (!status.canTransitionTo(newStatus)) {
            throw new InvalidStatusChangeException(status, newStatus);
        }

        status = newStatus;

        if (newStatus.isFinal()) {
            completedAt = now;
        }
    }

    private void assertNotCompleted() {
        if (completedAt != null) {
            throw new TicketException(TICKET_CANNOT_UPDATED);
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public String getDescription() {
        return description;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Integer getPriority() {
        return priority;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Ticket ticket = (Ticket) o;
        return Objects.equals(id, ticket.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

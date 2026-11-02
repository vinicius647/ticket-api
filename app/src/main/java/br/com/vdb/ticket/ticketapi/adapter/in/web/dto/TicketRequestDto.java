package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketRequestDto(

        Long id,

        @NotBlank(message = "Name is mandatory")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Description is mandatory")
        String description,

        TicketStatus status,

        @NotNull(message = "Priority is mandatory")
        @Min(value = 0, message = "Priority must be zero or greater")
        Integer priority
) {
}

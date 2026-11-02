package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.ChangeStatusDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.InProgressMessageDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.PageResponse;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.Summary;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.TicketRequestDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.TicketResponseDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.mapper.TicketWebMapper;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.domain.exception.ParsingTokenException;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_TOKEN;

@Tag(name = "Tickets")
@SecurityRequirement(name = "bearerAuth")
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/tickets")
public class TicketController {

    private static final String USER_EMAIL_CLAIM = "userEmail";
    private static final TicketWebMapper mapper = TicketWebMapper.INSTANCE;

    private final TicketUseCase ticketUseCase;

    @Operation(summary = "Create a ticket owned by the authenticated user")
    @PostMapping
    public ResponseEntity<TicketResponseDto> createTicket(@RequestBody @Valid TicketRequestDto ticket,
                                                          @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        var createdTicket = ticketUseCase.createTicket(mapper.toCreateCommand(ticket), getUserEmail(jwt));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponseDto(createdTicket));
    }

    @Operation(summary = "Update a ticket's name, description and priority")
    @PutMapping
    public ResponseEntity<Void> updateTicket(@RequestBody @Valid TicketRequestDto ticket) {
        ticketUseCase.updateTicket(mapper.toUpdateCommand(ticket));
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get a ticket by id")
    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketResponseDto> getTicketById(@PathVariable Long ticketId) {
        var ticket = ticketUseCase.getTicketById(ticketId);
        return ResponseEntity.ok(mapper.toResponseDto(ticket));
    }

    @Operation(summary = "Count tickets by status in a period")
    @GetMapping("/summary")
    public ResponseEntity<List<Summary>> getSummary(@RequestParam(value = "startDate") LocalDateTime startDate,
                                                    @RequestParam(value = "endDate", required = false) LocalDateTime endDate) {
        var summary = ticketUseCase.getSummary(startDate, endDate);
        return ResponseEntity.ok(summary.stream().map(mapper::toSummary).toList());
    }

    @Operation(summary = "List the authenticated user's tickets")
    @GetMapping
    public PageResponse<TicketResponseDto> getTickets(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam @NotNull LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt
    ) {
        var tickets = ticketUseCase.getTickets(status, startDate, endDate, page, size, getUserEmail(jwt));
        return new PageResponse<>(
                tickets.content().stream().map(mapper::toResponseDto).toList(),
                tickets.page(),
                tickets.size(),
                tickets.totalElements(),
                tickets.totalPages(),
                tickets.first(),
                tickets.last()
        );
    }

    @Operation(summary = "Change a ticket's status")
    @PutMapping("/change-status")
    public ResponseEntity<Void> changeStatus(@RequestBody @Valid ChangeStatusDto request) {
        ticketUseCase.changeStatus(request.ticketId(), request.newStatus());
        return ResponseEntity.ok().build();
    }

    /**
     * Lets the in-progress flow run without a Kafka broker, which is the case in the dev profile.
     * It does the same as InProgressKafkaConsumer.
     */
    @Operation(summary = "Simulate an in-progress Kafka message")
    @PutMapping("/simulate-kafka-consumer")
    public ResponseEntity<Void> simulateKafkaConsumer(@RequestBody @Valid InProgressMessageDto message) {
        if (!ticketUseCase.startProgress(message.ticketId())) {
            log.error("Ticket {} cannot be moved to IN_PROGRESS", message.ticketId());
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "List the 10 highest priority open tickets")
    @GetMapping("/top10-priority-open")
    public ResponseEntity<List<TicketResponseDto>> getTop10PriorityOpenTickets() {
        var tickets = ticketUseCase.getTop10PriorityOpenTickets();
        return ResponseEntity.ok().body(tickets.stream().map(mapper::toResponseDto).toList());
    }

    private String getUserEmail(Jwt jwt) {
        var userEmail = jwt.getClaimAsString(USER_EMAIL_CLAIM);
        if (userEmail == null) {
            throw new ParsingTokenException(INVALID_TOKEN);
        }
        return userEmail;
    }

}

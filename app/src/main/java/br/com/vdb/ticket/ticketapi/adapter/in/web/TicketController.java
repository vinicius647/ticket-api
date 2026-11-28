package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.ChangeStatusDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.PageResponse;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.Summary;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.TicketRequestDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.TicketResponseDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.mapper.TicketWebMapper;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.domain.exception.ParsingTokenException;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Value;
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

/**
 * Every endpoint shares the "tickets" rate limiter and bulkhead (see resilience4j in application.yml). A request over
 * the rate limit gets 429, and one over the concurrency limit gets 503 (see RestExceptionHandler).
 */
@Tag(name = "Tickets")
@SecurityRequirement(name = "bearerAuth")
@RateLimiter(name = TicketController.RESILIENCE_NAME)
@Bulkhead(name = TicketController.RESILIENCE_NAME)
@RestController
@RequestMapping("/tickets")
public class TicketController {

    static final String RESILIENCE_NAME = "tickets";
    private static final String FALLBACK_EMAIL_CLAIM = "email";
    private static final TicketWebMapper mapper = TicketWebMapper.INSTANCE;

    private final TicketUseCase ticketUseCase;
    private final TicketQueueUseCase ticketQueueUseCase;
    private final String emailClaim;

    public TicketController(TicketUseCase ticketUseCase, TicketQueueUseCase ticketQueueUseCase,
                            @Value("${ticket.security.email-claim}") String emailClaim) {
        this.ticketUseCase = ticketUseCase;
        this.ticketQueueUseCase = ticketQueueUseCase;
        this.emailClaim = emailClaim;
    }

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

    @Operation(summary = "List tickets, newest first",
            description = "All filters are optional. The dates filter on the creation date.")
    @GetMapping
    public PageResponse<TicketResponseDto> getTickets(
            @RequestParam(required = false) TicketStatus status,
            @Parameter(description = "Email of the user who created the ticket")
            @RequestParam(required = false) String userEmail,
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        var filter = new TicketFilter(status, userEmail, startDate, endDate);
        return toPageResponse(ticketUseCase.getTickets(filter, page, size));
    }

    @Operation(summary = "Change a ticket's status",
            description = "Allowed: OPEN to CANCELED, and IN_PROGRESS to CLOSED, TIMED_OUT or CANCELED. "
                    + "OPEN to IN_PROGRESS goes through POST /tickets/queue/next.")
    @PutMapping("/change-status")
    public ResponseEntity<TicketResponseDto> changeStatus(@RequestBody @Valid ChangeStatusDto request) {
        var ticket = ticketUseCase.changeStatus(request.ticketId(), request.newStatus());
        return ResponseEntity.ok(mapper.toResponseDto(ticket));
    }

    @Operation(summary = "Count tickets in each status",
            description = "Every status is listed, including those with no tickets. "
                    + "The optional dates filter on the creation date.")
    @GetMapping("/summary")
    public ResponseEntity<List<Summary>> getSummary(@RequestParam(required = false) LocalDateTime startDate,
                                                    @RequestParam(required = false) LocalDateTime endDate) {
        var summary = ticketUseCase.getSummary(startDate, endDate);
        return ResponseEntity.ok(summary.stream().map(mapper::toSummary).toList());
    }

    @Operation(summary = "Take the next tickets from the processing queue",
            description = "Moves up to limit OPEN tickets to IN_PROGRESS, highest priority first and then oldest. "
                    + "Concurrent callers never receive the same ticket. Returns 204 when the queue is empty.")
    @PostMapping("/queue/next")
    public ResponseEntity<List<TicketResponseDto>> processNext(
            @RequestParam(defaultValue = "1") @Min(1) @Max(100) int limit) {
        var tickets = ticketQueueUseCase.processNext(limit);
        if (tickets.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(tickets.stream().map(mapper::toResponseDto).toList());
    }

    @Operation(summary = "View the processing queue in processing order")
    @GetMapping("/queue")
    public PageResponse<TicketResponseDto> getQueue(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return toPageResponse(ticketQueueUseCase.getQueue(page, size));
    }

    private static PageResponse<TicketResponseDto> toPageResponse(PageResult<Ticket> tickets) {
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

    private String getUserEmail(Jwt jwt) {
        var userEmail = jwt.getClaimAsString(emailClaim);
        if (userEmail == null) {
            userEmail = jwt.getClaimAsString(FALLBACK_EMAIL_CLAIM);
        }
        if (userEmail == null) {
            throw new ParsingTokenException(INVALID_TOKEN);
        }
        return userEmail;
    }

}

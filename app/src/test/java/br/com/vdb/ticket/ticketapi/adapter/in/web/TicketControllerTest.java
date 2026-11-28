package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.config.SecurityConfig;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.domain.exception.ConcurrentTicketUpdateException;
import br.com.vdb.ticket.ticketapi.domain.exception.InvalidStatusChangeException;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.START_PROGRESS_THROUGH_QUEUE;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TICKET_NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
@Import(SecurityConfig.class)
class TicketControllerTest {

    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 3, 1, 9, 30, 15, 123_456_000);
    private static final String TICKET_JSON = """
            {"name": "VPN", "description": "Cannot connect", "priority": 5}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketUseCase ticketUseCase;

    @MockitoBean
    private TicketQueueUseCase ticketQueueUseCase;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsRequestsWithoutAToken() throws Exception {
        mockMvc.perform(get("/tickets")).andExpect(status().isUnauthorized());
        verifyNoInteractions(ticketUseCase);
    }

    @Test
    void createTicketUsesTheEmailFromTheConfiguredClaim() throws Exception {
        when(ticketUseCase.createTicket(any(), eq("user@test.com"))).thenReturn(ticket(TicketStatus.OPEN));

        mockMvc.perform(post("/tickets")
                        .with(jwt().jwt(token -> token.claim("userEmail", "user@test.com")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TICKET_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdAt").value("2026-03-01T09:30:15"));

        verify(ticketUseCase).createTicket(new CreateTicketCommand("VPN", "Cannot connect", 5), "user@test.com");
    }

    @Test
    void createTicketFallsBackToTheStandardEmailClaim() throws Exception {
        when(ticketUseCase.createTicket(any(), eq("other@test.com"))).thenReturn(ticket(TicketStatus.OPEN));

        mockMvc.perform(post("/tickets")
                        .with(jwt().jwt(token -> token.claim("email", "other@test.com")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TICKET_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    void createTicketFailsWhenTheTokenHasNoEmail() throws Exception {
        mockMvc.perform(post("/tickets")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TICKET_JSON))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(ticketUseCase);
    }

    @Test
    void createTicketValidatesTheBody() throws Exception {
        mockMvc.perform(post("/tickets")
                        .with(jwt().jwt(token -> token.claim("userEmail", "user@test.com")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"priority\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.priority").exists());
    }

    @Test
    void listTicketsPassesTheOptionalFilters() throws Exception {
        when(ticketUseCase.getTickets(any(), eq(1), eq(10)))
                .thenReturn(new br.com.vdb.ticket.ticketapi.domain.model.PageResult<>(
                        List.of(ticket(TicketStatus.OPEN)), 1, 10, 11, 2, false, true));

        mockMvc.perform(get("/tickets")
                        .with(jwt())
                        .param("status", "OPEN")
                        .param("userEmail", "user@test.com")
                        .param("startDate", "2026-03-01T00:00:00")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.totalElements").value(11));

        verify(ticketUseCase).getTickets(
                new TicketFilter(TicketStatus.OPEN, "user@test.com", LocalDateTime.of(2026, 3, 1, 0, 0), null), 1, 10);
    }

    @Test
    void listTicketsRejectsPagesThatAreTooLarge() throws Exception {
        mockMvc.perform(get("/tickets").with(jwt()).param("size", "101"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ticketUseCase);
    }

    @Test
    void changeStatusReturnsTheUpdatedTicket() throws Exception {
        when(ticketUseCase.changeStatus(1L, TicketStatus.CLOSED)).thenReturn(ticket(TicketStatus.CLOSED));

        mockMvc.perform(put("/tickets/change-status")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticketId\": 1, \"newStatus\": \"CLOSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void changeStatusReturnsBadRequestForStartingProgressOutsideTheQueue() throws Exception {
        when(ticketUseCase.changeStatus(1L, TicketStatus.IN_PROGRESS))
                .thenThrow(new TicketException(START_PROGRESS_THROUGH_QUEUE));

        mockMvc.perform(put("/tickets/change-status")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticketId\": 1, \"newStatus\": \"IN_PROGRESS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(START_PROGRESS_THROUGH_QUEUE));
    }

    @Test
    void changeStatusReturnsConflictWhenTheTicketChangedConcurrently() throws Exception {
        when(ticketUseCase.changeStatus(1L, TicketStatus.CANCELED))
                .thenThrow(new ConcurrentTicketUpdateException(new RuntimeException()));

        mockMvc.perform(put("/tickets/change-status")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticketId\": 1, \"newStatus\": \"CANCELED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("ConcurrentTicketUpdateException"));
    }

    @Test
    void processNextReturnsTheTicketsTakenFromTheQueue() throws Exception {
        when(ticketQueueUseCase.processNext(2)).thenReturn(List.of(ticket(TicketStatus.IN_PROGRESS)));

        mockMvc.perform(post("/tickets/queue/next").with(jwt()).param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"));
    }

    @Test
    void processNextReturnsNoContentWhenTheQueueIsEmpty() throws Exception {
        when(ticketQueueUseCase.processNext(1)).thenReturn(List.of());

        mockMvc.perform(post("/tickets/queue/next").with(jwt()))
                .andExpect(status().isNoContent());
    }

    @Test
    void summaryListsTheCountPerStatus() throws Exception {
        when(ticketUseCase.getSummary(null, null)).thenReturn(List.of(
                new TicketSummary(TicketStatus.OPEN, 3L), new TicketSummary(TicketStatus.CLOSED, 0L)));

        mockMvc.perform(get("/tickets/summary").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].count").value(3))
                .andExpect(jsonPath("$[1].count").value(0));
    }

    @Test
    void updateTicketPassesTheCommandToTheUseCase() throws Exception {
        mockMvc.perform(put("/tickets")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\": 1, \"name\": \"VPN\", \"description\": \"Still failing\", \"priority\": 7}"))
                .andExpect(status().isOk());

        verify(ticketUseCase).updateTicket(new UpdateTicketCommand(1L, "VPN", "Still failing", null, 7));
    }

    @Test
    void getTicketByIdReturnsTheTicket() throws Exception {
        when(ticketUseCase.getTicketById(1L)).thenReturn(ticket(TicketStatus.CLOSED));

        mockMvc.perform(get("/tickets/1").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.completedAt").value("2026-03-01T10:30:15"));
    }

    @Test
    void getTicketByIdReturnsBadRequestWhenItDoesNotExist() throws Exception {
        when(ticketUseCase.getTicketById(99L)).thenThrow(new TicketException(TICKET_NOT_FOUND));

        mockMvc.perform(get("/tickets/99").with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(TICKET_NOT_FOUND));
    }

    @Test
    void changeStatusReturnsBadRequestForAnInvalidTransition() throws Exception {
        when(ticketUseCase.changeStatus(1L, TicketStatus.OPEN))
                .thenThrow(new InvalidStatusChangeException(TicketStatus.CLOSED, TicketStatus.OPEN));

        mockMvc.perform(put("/tickets/change-status")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticketId\": 1, \"newStatus\": \"OPEN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("InvalidStatusChangeException"))
                .andExpect(jsonPath("$.message").value("Invalid status change from CLOSED to OPEN"));
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/tickets")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("JsonParseException"));
    }

    @Test
    void otherSpringErrorsUseTheStandardErrorBody() throws Exception {
        mockMvc.perform(delete("/tickets").with(jwt()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.title").value("InternalErrorException"));
    }

    private static Ticket ticket(TicketStatus status) {
        return new Ticket(1L, "VPN", "user@test.com", "Cannot connect", status, 5, CREATED_AT,
                status.isFinal() ? CREATED_AT.plusHours(1) : null, 0L);
    }

}

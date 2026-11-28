package br.com.vdb.ticket.ticketapi;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketQueueUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketTimeoutUseCase;
import br.com.vdb.ticket.ticketapi.application.port.in.TicketUseCase;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.exception.ConcurrentTicketUpdateException;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the queue, timeout and query logic against a real PostgreSQL, since row locking and SKIP LOCKED are what
 * keep concurrent requests consistent.
 */
@Testcontainers
@SpringBootTest(properties = "ticket.timeout-batch-size=2")
class TicketPostgresIT {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired
    private TicketUseCase ticketUseCase;

    @Autowired
    private TicketQueueUseCase ticketQueueUseCase;

    @Autowired
    private TicketTimeoutUseCase ticketTimeoutUseCase;

    @Autowired
    private TicketRepositoryPort repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Clock clock;

    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from ticket");
        now = LocalDateTime.now(clock);
    }

    @Test
    void queueTakesHighestPriorityFirstThenOldest() {
        var lowOld = insert("low-old", 1, now.minusHours(5));
        var highNew = insert("high-new", 5, now.minusHours(1));
        var highOld = insert("high-old", 5, now.minusHours(3));
        var middle = insert("middle", 3, now.minusHours(4));
        insert("not-open", 9, now.minusHours(6), TicketStatus.IN_PROGRESS);

        assertThat(ticketQueueUseCase.getQueue(0, 10).content()).extracting(Ticket::getId)
                .containsExactly(highOld.getId(), highNew.getId(), middle.getId(), lowOld.getId());

        var taken = ticketQueueUseCase.processNext(2);

        assertThat(taken).extracting(Ticket::getId).containsExactly(highOld.getId(), highNew.getId());
        assertThat(repository.findById(highOld.getId()).orElseThrow().getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticketQueueUseCase.getQueue(0, 10).content()).extracting(Ticket::getId)
                .containsExactly(middle.getId(), lowOld.getId());
    }

    @Test
    void concurrentWorkersNeverTakeTheSameTicket() throws Exception {
        int tickets = 60;
        IntStream.range(0, tickets).forEach(i -> insert("t" + i, i % 7, now.minusMinutes(i)));

        int workers = 8;
        var start = new CountDownLatch(1);
        List<Long> taken = Collections.synchronizedList(new ArrayList<>());
        Callable<Void> worker = () -> {
            start.await();
            List<Ticket> batch;
            do {
                batch = ticketQueueUseCase.processNext(3);
                batch.forEach(ticket -> taken.add(ticket.getId()));
            } while (!batch.isEmpty());
            return null;
        };

        try (var executor = Executors.newFixedThreadPool(workers)) {
            var futures = IntStream.range(0, workers).mapToObj(i -> executor.submit(worker)).toList();
            start.countDown();
            for (var future : futures) {
                future.get();
            }
        }

        assertThat(taken).hasSize(tickets);
        assertThat(new HashSet<>(taken)).hasSize(tickets);
        assertThat(count(TicketStatus.IN_PROGRESS)).isEqualTo(tickets);
    }

    @Test
    void savingAStaleCopyFailsInsteadOfOverwriting() {
        var ticket = insert("vpn", 1, now);
        var staleCopy = repository.findById(ticket.getId()).orElseThrow();

        ticketUseCase.changeStatus(ticket.getId(), TicketStatus.CANCELED);
        staleCopy.update("renamed", null, null, null);

        assertThatThrownBy(() -> repository.save(staleCopy)).isInstanceOf(ConcurrentTicketUpdateException.class);
        assertThat(repository.findById(ticket.getId()).orElseThrow().getStatus()).isEqualTo(TicketStatus.CANCELED);
    }

    @Test
    void timeoutFinalizesOnlyOpenTicketsOlderThan24HoursInBatches() {
        var old1 = insert("old1", 1, now.minusHours(30));
        var old2 = insert("old2", 1, now.minusHours(26));
        var old3 = insert("old3", 1, now.minusHours(25));
        var recent = insert("recent", 1, now.minusHours(23));
        var oldInProgress = insert("old-in-progress", 1, now.minusHours(48), TicketStatus.IN_PROGRESS);
        var staleCopy = repository.findById(old1.getId()).orElseThrow();

        assertThat(ticketTimeoutUseCase.finalizeTickets()).isEqualTo(3);

        for (var id : List.of(old1.getId(), old2.getId(), old3.getId())) {
            var ticket = repository.findById(id).orElseThrow();
            assertThat(ticket.getStatus()).isEqualTo(TicketStatus.TIMED_OUT);
            assertThat(ticket.getCompletedAt()).isNotNull();
            assertThat(ticket.getVersion()).isEqualTo(1L);
        }
        assertThat(repository.findById(recent.getId()).orElseThrow().getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(repository.findById(oldInProgress.getId()).orElseThrow().getStatus())
                .isEqualTo(TicketStatus.IN_PROGRESS);

        // A request that read the ticket before the timeout must not bring it back to life
        staleCopy.changeStatus(TicketStatus.CANCELED, now);
        assertThatThrownBy(() -> repository.save(staleCopy)).isInstanceOf(ConcurrentTicketUpdateException.class);
    }

    @Test
    void listingFiltersAreOptionalAndCombinable() {
        var a = insert("a", 1, now.minusHours(3), TicketStatus.OPEN, "ana@test.com");
        var b = insert("b", 1, now.minusHours(2), TicketStatus.IN_PROGRESS, "ana@test.com");
        var c = insert("c", 1, now.minusHours(1), TicketStatus.OPEN, "bob@test.com");

        assertThat(ids(new TicketFilter(null, null, null, null))).containsExactly(c.getId(), b.getId(), a.getId());
        assertThat(ids(new TicketFilter(TicketStatus.OPEN, null, null, null))).containsExactly(c.getId(), a.getId());
        assertThat(ids(new TicketFilter(null, "ana@test.com", null, null))).containsExactly(b.getId(), a.getId());
        assertThat(ids(new TicketFilter(TicketStatus.OPEN, "ana@test.com", null, null))).containsExactly(a.getId());
        assertThat(ids(new TicketFilter(null, null, now.minusMinutes(150), now.minusMinutes(90))))
                .containsExactly(b.getId());

        var page = ticketUseCase.getTickets(new TicketFilter(null, null, null, null), 1, 2);
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.content()).extracting(Ticket::getId).containsExactly(a.getId());
    }

    @Test
    void summaryCountsEveryStatus() {
        insert("a", 1, now.minusDays(2), TicketStatus.OPEN, "ana@test.com");
        insert("b", 1, now.minusHours(2), TicketStatus.OPEN, "ana@test.com");
        insert("c", 1, now.minusHours(1), TicketStatus.CLOSED, "ana@test.com");

        assertThat(ticketUseCase.getSummary(null, null)).containsExactly(
                new TicketSummary(TicketStatus.OPEN, 2L),
                new TicketSummary(TicketStatus.IN_PROGRESS, 0L),
                new TicketSummary(TicketStatus.CLOSED, 1L),
                new TicketSummary(TicketStatus.CANCELED, 0L),
                new TicketSummary(TicketStatus.TIMED_OUT, 0L));
        assertThat(ticketUseCase.getSummary(now.minusDays(1), null))
                .contains(new TicketSummary(TicketStatus.OPEN, 1L), new TicketSummary(TicketStatus.CLOSED, 1L));
        assertThat(ticketUseCase.getSummary(null, now.minusDays(1)))
                .contains(new TicketSummary(TicketStatus.OPEN, 1L), new TicketSummary(TicketStatus.CLOSED, 0L));
    }

    private List<Long> ids(TicketFilter filter) {
        return ticketUseCase.getTickets(filter, 0, 20).content().stream().map(Ticket::getId).toList();
    }

    private long count(TicketStatus status) {
        return jdbcTemplate.queryForObject("select count(*) from ticket where status = ?", Long.class, status.name());
    }

    private Ticket insert(String name, int priority, LocalDateTime createdAt) {
        return insert(name, priority, createdAt, TicketStatus.OPEN);
    }

    private Ticket insert(String name, int priority, LocalDateTime createdAt, TicketStatus status) {
        return insert(name, priority, createdAt, status, "user@test.com");
    }

    private Ticket insert(String name, int priority, LocalDateTime createdAt, TicketStatus status, String email) {
        var completedAt = status.isFinal() ? createdAt.plusMinutes(10) : null;
        return repository.save(new Ticket(null, name, email, "description", status, priority, createdAt,
                completedAt, null));
    }

}

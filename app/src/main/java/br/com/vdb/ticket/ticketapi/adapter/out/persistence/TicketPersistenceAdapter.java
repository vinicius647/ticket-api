package br.com.vdb.ticket.ticketapi.adapter.out.persistence;

import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public class TicketPersistenceAdapter implements TicketRepositoryPort {

    private static final TicketPersistenceMapper mapper = TicketPersistenceMapper.INSTANCE;

    private final TicketJpaRepository repository;

    @Override
    public Ticket save(Ticket ticket) {
        return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(ticket)));
    }

    @Override
    public Optional<Ticket> findById(Long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Ticket> findByIdWithOptimisticLock(Long id) {
        return repository.findByIdWithOptimisticLock(id).map(mapper::toDomain);
    }

    @Override
    public int updateTimeoutTickets(LocalDateTime limitDate, LocalDateTime now) {
        return repository.updateTimeoutTickets(limitDate, now);
    }

    @Override
    public PageResult<Ticket> findTickets(String userEmail, TicketStatus status, LocalDateTime startDate,
                                          LocalDateTime endDate, int page, int size) {
        var pageable = PageRequest.of(
                page, size,
                Sort.by("createdAt")
        );

        var pageTickets = repository.findTickets(userEmail, status, startDate, endDate, pageable);

        return new PageResult<>(
                pageTickets.getContent().stream().map(mapper::toDomain).toList(),
                pageTickets.getNumber(),
                pageTickets.getSize(),
                pageTickets.getTotalElements(),
                pageTickets.getTotalPages(),
                pageTickets.isFirst(),
                pageTickets.isLast()
        );
    }

    @Override
    public List<TicketSummary> getSummary(LocalDateTime startDate, LocalDateTime endDate) {
        return repository.getSummary(startDate, endDate);
    }

    @Override
    public List<Ticket> findTopPriorityTickets(TicketStatus status, int limit) {
        return repository.findTopPriorityTickets(status, PageRequest.of(0, limit)).stream()
                .map(mapper::toDomain)
                .toList();
    }

}

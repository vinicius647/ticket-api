package br.com.vdb.ticket.ticketapi.adapter.out.persistence;

import br.com.vdb.ticket.ticketapi.application.port.in.TicketFilter;
import br.com.vdb.ticket.ticketapi.application.port.out.TicketRepositoryPort;
import br.com.vdb.ticket.ticketapi.domain.exception.ConcurrentTicketUpdateException;
import br.com.vdb.ticket.ticketapi.domain.model.PageResult;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public class TicketPersistenceAdapter implements TicketRepositoryPort {

    private static final TicketPersistenceMapper mapper = TicketPersistenceMapper.INSTANCE;
    private static final String CREATED_AT = "createdAt";

    private final TicketJpaRepository repository;
    private final EntityManager entityManager;

    @Override
    public Ticket save(Ticket ticket) {
        try {
            return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(ticket)));
        } catch (OptimisticLockingFailureException ex) {
            throw new ConcurrentTicketUpdateException(ex);
        }
    }

    @Override
    public Optional<Ticket> findById(Long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Transactional
    @Override
    public int timeOutOpenTickets(LocalDateTime limitDate, LocalDateTime now, int batchSize) {
        var ids = repository.findTimedOutCandidates(limitDate, Limit.of(batchSize));
        if (ids.isEmpty()) {
            return 0;
        }
        repository.timeOut(ids, now);
        // Report the batch as full when it was, so the caller keeps going even if some tickets left OPEN meanwhile
        return ids.size();
    }

    @Override
    public PageResult<Ticket> findTickets(TicketFilter filter, int page, int size) {
        Specification<TicketEntity> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.userEmail() != null) {
                predicates.add(builder.equal(root.get("userEmail"), filter.userEmail()));
            }
            if (filter.startDate() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get(CREATED_AT), filter.startDate()));
            }
            if (filter.endDate() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get(CREATED_AT), filter.endDate()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc(CREATED_AT), Sort.Order.desc("id")));
        return toPageResult(repository.findAll(specification, pageable));
    }

    @Override
    public Map<TicketStatus, Long> countByStatus(LocalDateTime startDate, LocalDateTime endDate) {
        var builder = entityManager.getCriteriaBuilder();
        var query = builder.createTupleQuery();
        var root = query.from(TicketEntity.class);

        List<Predicate> predicates = new ArrayList<>();
        if (startDate != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.get(CREATED_AT), startDate));
        }
        if (endDate != null) {
            predicates.add(builder.lessThanOrEqualTo(root.get(CREATED_AT), endDate));
        }

        var status = root.<TicketStatus>get("status");
        var count = builder.count(root);
        query.multiselect(status, count)
                .where(predicates.toArray(Predicate[]::new))
                .groupBy(status);

        Map<TicketStatus, Long> counts = new EnumMap<>(TicketStatus.class);
        entityManager.createQuery(query).getResultList()
                .forEach(tuple -> counts.put(tuple.get(status), tuple.get(count)));
        return counts;
    }

    @Override
    public List<Ticket> lockNextInQueue(int limit) {
        return repository.lockNextInQueue(limit).stream().map(mapper::toDomain).toList();
    }

    @Override
    public PageResult<Ticket> findQueue(int page, int size) {
        return toPageResult(repository.findQueue(TicketStatus.OPEN, PageRequest.of(page, size)));
    }

    private static PageResult<Ticket> toPageResult(Page<TicketEntity> page) {
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

}

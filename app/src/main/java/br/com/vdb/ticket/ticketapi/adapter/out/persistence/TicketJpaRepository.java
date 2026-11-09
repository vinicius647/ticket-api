package br.com.vdb.ticket.ticketapi.adapter.out.persistence;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TicketJpaRepository extends JpaRepository<TicketEntity, Long>, JpaSpecificationExecutor<TicketEntity> {

    @Query("""
               select t.id from TicketEntity t
               where t.status = 'OPEN'
               and t.createdAt < :limitDate
               order by t.createdAt
            """)
    List<Long> findTimedOutCandidates(@Param("limitDate") LocalDateTime limitDate, Limit limit);

    /**
     * Increments the version so that requests holding an older copy of these tickets fail instead of overwriting
     * the timeout. The status check skips tickets that left OPEN after being selected.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
               update TicketEntity t
               set t.status = 'TIMED_OUT',
               t.completedAt = :now,
               t.version = coalesce(t.version, 0) + 1
               where t.id in :ids
               and t.status = 'OPEN'
            """)
    int timeOut(@Param("ids") List<Long> ids, @Param("now") LocalDateTime now);

    /**
     * Locks the head of the processing queue. SKIP LOCKED lets concurrent workers take different tickets instead of
     * waiting for each other.
     */
    @Query(value = """
               select * from ticket
               where status = 'OPEN'
               order by priority desc, created_at asc, identifier asc
               limit :limit
               for update skip locked
            """, nativeQuery = true)
    List<TicketEntity> lockNextInQueue(@Param("limit") int limit);

    @Query("""
               select t from TicketEntity t
               where t.status = :status
               order by t.priority desc, t.createdAt asc, t.id asc
            """)
    Page<TicketEntity> findQueue(@Param("status") TicketStatus status, Pageable pageable);

}

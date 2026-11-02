package br.com.vdb.ticket.ticketapi.adapter.out.persistence;

import br.com.vdb.ticket.ticketapi.domain.model.TicketStatus;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketJpaRepository extends JpaRepository<TicketEntity, Long> {

    @Lock(LockModeType.OPTIMISTIC)
    @Query("select t from TicketEntity t where t.id = :id")
    Optional<TicketEntity> findByIdWithOptimisticLock(@Param("id") Long id);

    @Modifying
    @Query("""
               update TicketEntity t
               set t.status = 'TIME_OUT',
               t.completedAt = :now
               where t.status = 'OPEN'
               and t.createdAt < :limitDate
            """)
    int updateTimeoutTickets(
            @Param("limitDate") LocalDateTime limitDate,
            @Param("now") LocalDateTime now
    );

    @Query("""
               select t from TicketEntity t
               where t.userEmail = :userEmail
               and (cast(:status as string) is null or t.status = :status)
               and t.createdAt >= :startDate
               and t.createdAt <= coalesce(:endDate, t.createdAt)
            """)
    Page<TicketEntity> findTickets(@Param("userEmail") String userEmail,
                                   @Param("status") TicketStatus status,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate,
                                   Pageable pageable);

    @Query("""
               select new br.com.vdb.ticket.ticketapi.domain.model.TicketSummary(t.status, count(t)) from TicketEntity t
               where t.createdAt >= :startDate
               and t.createdAt <= coalesce(:endDate, t.createdAt)
               group by t.status order by t.status
            """)
    List<TicketSummary> getSummary(@Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate);

    @Query("""
                select t from TicketEntity t
                where t.status = :status
                order by t.priority desc, t.createdAt desc
            """)
    List<TicketEntity> findTopPriorityTickets(
            @Param("status") TicketStatus status,
            Pageable pageable
    );

}

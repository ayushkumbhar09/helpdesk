package com.ayushkumbhar.helpdesk.repository;

import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /** The entity graph loads the related rows in the same query, which avoids the N+1 problem. */
    @EntityGraph(attributePaths = {"category", "requester", "assignee"})
    @Query("""
            select t from Ticket t
            where (:requesterId is null or t.requester.id = :requesterId)
              and (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
            """)
    Page<Ticket> search(@Param("requesterId") Long requesterId, @Param("status") TicketStatus status,
                        @Param("priority") Priority priority, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "requester", "assignee"})
    Optional<Ticket> findWithDetailsById(Long id);

    @Query("select t.status as status, count(t) as total from Ticket t group by t.status")
    List<StatusCount> countByStatus();

    @Query("select t.priority as priority, count(t) as total from Ticket t where t.status in :statuses group by t.priority")
    List<PriorityCount> countByPriority(@Param("statuses") Collection<TicketStatus> statuses);

    @Query("""
            select c.name as category, count(t) as total
            from Ticket t join t.category c
            where t.status in :statuses
            group by c.name
            order by count(t) desc, c.name
            """)
    List<CategoryCount> countByCategory(@Param("statuses") Collection<TicketStatus> statuses);

    long countByAssigneeIsNullAndStatusIn(Collection<TicketStatus> statuses);

    /** Null when no ticket has been resolved yet. */
    @Query(value = """
            SELECT AVG(TIMESTAMPDIFF(MINUTE, created_at, resolved_at))
            FROM Tickets
            WHERE resolved_at IS NOT NULL
            """, nativeQuery = true)
    BigDecimal averageResolutionMinutes();

    interface StatusCount {

        TicketStatus getStatus();

        long getTotal();
    }

    interface PriorityCount {

        Priority getPriority();

        long getTotal();
    }

    interface CategoryCount {

        String getCategory();

        long getTotal();
    }
}

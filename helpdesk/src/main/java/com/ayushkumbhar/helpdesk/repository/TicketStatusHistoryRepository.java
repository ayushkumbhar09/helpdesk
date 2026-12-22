package com.ayushkumbhar.helpdesk.repository;

import com.ayushkumbhar.helpdesk.entity.TicketStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketStatusHistoryRepository extends JpaRepository<TicketStatusHistory, Long> {

    @EntityGraph(attributePaths = "changedBy")
    List<TicketStatusHistory> findByTicketIdOrderById(Long ticketId);
}

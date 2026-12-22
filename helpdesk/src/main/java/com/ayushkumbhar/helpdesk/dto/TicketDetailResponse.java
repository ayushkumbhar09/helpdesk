package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import java.time.Instant;
import java.util.List;

/** allowedNextStatuses lets the client show only the buttons that will work. */
public record TicketDetailResponse(
        Long id, String title, String description, TicketStatus status, Priority priority, String category,
        PersonResponse requester, PersonResponse assignee,
        Instant createdAt, Instant updatedAt, Instant resolvedAt,
        List<TicketStatus> allowedNextStatuses) {

    public static TicketDetailResponse from(Ticket ticket, List<TicketStatus> allowedNextStatuses) {
        return new TicketDetailResponse(
                ticket.getId(), ticket.getTitle(), ticket.getDescription(), ticket.getStatus(),
                ticket.getPriority(), ticket.getCategory().getName(),
                PersonResponse.from(ticket.getRequester()), PersonResponse.from(ticket.getAssignee()),
                ticket.getCreatedAt(), ticket.getUpdatedAt(), ticket.getResolvedAt(), allowedNextStatuses);
    }
}

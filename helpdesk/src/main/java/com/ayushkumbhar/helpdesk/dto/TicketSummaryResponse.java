package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import java.time.Instant;

/** One row in a ticket list. */
public record TicketSummaryResponse(
        Long id, String title, TicketStatus status, Priority priority, String category,
        PersonResponse requester, PersonResponse assignee, Instant createdAt, Instant updatedAt) {

    public static TicketSummaryResponse from(Ticket ticket) {
        return new TicketSummaryResponse(
                ticket.getId(), ticket.getTitle(), ticket.getStatus(), ticket.getPriority(),
                ticket.getCategory().getName(), PersonResponse.from(ticket.getRequester()),
                PersonResponse.from(ticket.getAssignee()), ticket.getCreatedAt(), ticket.getUpdatedAt());
    }
}

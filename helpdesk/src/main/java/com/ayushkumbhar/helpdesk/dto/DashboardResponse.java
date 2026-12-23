package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Active tickets are open, in progress or waiting on the user.
 * averageResolutionHours is null until a ticket has been resolved.
 * aiReviewed counts AI suggestions that agents decided on, and aiUsed those they accepted or edited.
 */
public record DashboardResponse(
        Map<TicketStatus, Long> ticketsByStatus, Map<Priority, Long> activeByPriority,
        List<CategoryTotal> activeByCategory, long unassignedActive, BigDecimal averageResolutionHours,
        long aiReviewed, long aiUsed) {

    public record CategoryTotal(String category, long total) {
    }
}

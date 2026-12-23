package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import java.math.BigDecimal;
import java.util.Map;

/**
 * averageResolutionHours is null until a ticket has been resolved.
 * aiReviewed counts AI suggestions that agents decided on, and aiUsed those they accepted or edited.
 */
public record DashboardResponse(
        Map<TicketStatus, Long> ticketsByStatus, long unassignedActive, BigDecimal averageResolutionHours,
        long aiReviewed, long aiUsed) {
}

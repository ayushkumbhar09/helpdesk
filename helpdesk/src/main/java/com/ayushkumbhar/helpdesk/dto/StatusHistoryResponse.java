package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.entity.TicketStatusHistory;
import java.time.Instant;

public record StatusHistoryResponse(
        TicketStatus fromStatus, TicketStatus toStatus, PersonResponse changedBy, Instant changedAt) {

    public static StatusHistoryResponse from(TicketStatusHistory entry) {
        return new StatusHistoryResponse(entry.getFromStatus(), entry.getToStatus(),
                PersonResponse.from(entry.getChangedBy()), entry.getChangedAt());
    }
}

package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull TicketStatus status) {
}

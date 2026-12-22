package com.ayushkumbhar.helpdesk.dto;

import jakarta.validation.constraints.NotNull;

public record AssignTicketRequest(@NotNull Long assigneeId) {
}

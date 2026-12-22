package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Priority;
import jakarta.validation.constraints.NotNull;

public record UpdatePriorityRequest(@NotNull Priority priority) {
}

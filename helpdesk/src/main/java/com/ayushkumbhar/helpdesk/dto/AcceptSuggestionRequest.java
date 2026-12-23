package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Priority;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The values the agent settled on, changed or not. An empty reply means that none is sent. */
public record AcceptSuggestionRequest(
        @NotNull Long categoryId, @NotNull Priority priority, @Size(max = 5000) String reply) {
}

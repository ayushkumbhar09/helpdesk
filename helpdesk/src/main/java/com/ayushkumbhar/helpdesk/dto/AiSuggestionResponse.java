package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.AiSuggestion;
import com.ayushkumbhar.helpdesk.entity.Category;
import com.ayushkumbhar.helpdesk.entity.Priority;
import java.time.Instant;

/** categoryId is null when the model's category no longer exists. */
public record AiSuggestionResponse(
        Long id, Long categoryId, Priority priority, String reply, String modelName, Instant createdAt) {

    public static AiSuggestionResponse from(AiSuggestion suggestion) {
        Category category = suggestion.getSuggestedCategory();
        return new AiSuggestionResponse(suggestion.getId(), category == null ? null : category.getId(),
                suggestion.getSuggestedPriority(), suggestion.getDraftReply(),
                suggestion.getModelName(), suggestion.getCreatedAt());
    }
}

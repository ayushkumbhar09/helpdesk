package com.ayushkumbhar.helpdesk.dto;

/** pending is null when no suggestion is waiting for a decision. */
public record AiStatusResponse(boolean enabled, AiSuggestionResponse pending) {
}

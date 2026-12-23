package com.ayushkumbhar.helpdesk.controller;

import com.ayushkumbhar.helpdesk.dto.AcceptSuggestionRequest;
import com.ayushkumbhar.helpdesk.dto.AiStatusResponse;
import com.ayushkumbhar.helpdesk.dto.AiSuggestionResponse;
import com.ayushkumbhar.helpdesk.dto.TicketDetailResponse;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import com.ayushkumbhar.helpdesk.service.AiSuggestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AiSuggestionController {

    private final AiSuggestionService suggestionService;

    public AiSuggestionController(AiSuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping("/tickets/{ticketId}/ai-suggestions")
    public AiStatusResponse findStatus(@PathVariable Long ticketId, @AuthenticationPrincipal Jwt jwt) {
        return suggestionService.findStatus(ticketId, CurrentUser.from(jwt));
    }

    @PostMapping("/tickets/{ticketId}/ai-suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    public AiSuggestionResponse create(@PathVariable Long ticketId, @AuthenticationPrincipal Jwt jwt) {
        return suggestionService.create(ticketId, CurrentUser.from(jwt));
    }

    @PostMapping("/ai-suggestions/{id}/accept")
    public TicketDetailResponse accept(@PathVariable Long id, @Valid @RequestBody AcceptSuggestionRequest request,
                                       @AuthenticationPrincipal Jwt jwt) {
        return suggestionService.accept(id, request, CurrentUser.from(jwt));
    }

    @PostMapping("/ai-suggestions/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        suggestionService.reject(id, CurrentUser.from(jwt));
    }
}

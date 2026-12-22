package com.ayushkumbhar.helpdesk.controller;

import com.ayushkumbhar.helpdesk.dto.AssignTicketRequest;
import com.ayushkumbhar.helpdesk.dto.CommentResponse;
import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.dto.CreateTicketRequest;
import com.ayushkumbhar.helpdesk.dto.PageResponse;
import com.ayushkumbhar.helpdesk.dto.StatusHistoryResponse;
import com.ayushkumbhar.helpdesk.dto.TicketDetailResponse;
import com.ayushkumbhar.helpdesk.dto.TicketSummaryResponse;
import com.ayushkumbhar.helpdesk.dto.UpdatePriorityRequest;
import com.ayushkumbhar.helpdesk.dto.UpdateStatusRequest;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import com.ayushkumbhar.helpdesk.service.CommentService;
import com.ayushkumbhar.helpdesk.service.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final CommentService commentService;

    public TicketController(TicketService ticketService, CommentService commentService) {
        this.ticketService = ticketService;
        this.commentService = commentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDetailResponse create(@Valid @RequestBody CreateTicketRequest request,
                                       @AuthenticationPrincipal Jwt jwt) {
        return ticketService.create(request, CurrentUser.from(jwt));
    }

    @GetMapping
    public PageResponse<TicketSummaryResponse> search(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return ticketService.search(status, priority, page, size, CurrentUser.from(jwt));
    }

    @GetMapping("/{id}")
    public TicketDetailResponse findById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ticketService.findById(id, CurrentUser.from(jwt));
    }

    @PatchMapping("/{id}/status")
    public TicketDetailResponse changeStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request,
                                             @AuthenticationPrincipal Jwt jwt) {
        return ticketService.changeStatus(id, request.status(), CurrentUser.from(jwt));
    }

    @PatchMapping("/{id}/assignee")
    public TicketDetailResponse assign(@PathVariable Long id, @Valid @RequestBody AssignTicketRequest request,
                                       @AuthenticationPrincipal Jwt jwt) {
        return ticketService.assign(id, request.assigneeId(), CurrentUser.from(jwt));
    }

    @PatchMapping("/{id}/priority")
    public TicketDetailResponse changePriority(@PathVariable Long id,
                                               @Valid @RequestBody UpdatePriorityRequest request,
                                               @AuthenticationPrincipal Jwt jwt) {
        return ticketService.changePriority(id, request.priority(), CurrentUser.from(jwt));
    }

    @GetMapping("/{id}/history")
    public List<StatusHistoryResponse> findHistory(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ticketService.findHistory(id, CurrentUser.from(jwt));
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> findComments(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return commentService.findAll(id, CurrentUser.from(jwt));
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable Long id, @Valid @RequestBody CreateCommentRequest request,
                                      @AuthenticationPrincipal Jwt jwt) {
        return commentService.add(id, request, CurrentUser.from(jwt));
    }
}

package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.dto.CommentResponse;
import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.TicketComment;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.ForbiddenActionException;
import com.ayushkumbhar.helpdesk.repository.TicketCommentRepository;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CommentService {

    private final TicketCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final TicketFinder ticketFinder;

    public CommentService(TicketCommentRepository commentRepository, UserRepository userRepository,
                          TicketFinder ticketFinder) {
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.ticketFinder = ticketFinder;
    }

    public List<CommentResponse> findAll(Long ticketId, CurrentUser currentUser) {
        ticketFinder.getVisible(ticketId, currentUser);
        List<TicketComment> comments = currentUser.isStaff()
                ? commentRepository.findByTicketIdOrderById(ticketId)
                : commentRepository.findByTicketIdAndInternalNoteFalseOrderById(ticketId);
        return comments.stream().map(CommentResponse::from).toList();
    }

    @Transactional
    public CommentResponse add(Long ticketId, CreateCommentRequest request, CurrentUser currentUser) {
        Ticket ticket = ticketFinder.getVisible(ticketId, currentUser);
        boolean internalNote = Boolean.TRUE.equals(request.internalNote());
        if (internalNote && !currentUser.isStaff()) {
            throw new ForbiddenActionException("Only agents and admins can write internal notes");
        }
        if (ticket.getStatus().isFinal()) {
            throw new ConflictException("This ticket is finished and can no longer be changed");
        }
        User author = userRepository.findById(currentUser.id())
                .filter(User::isActive)
                .orElseThrow(() -> new ForbiddenActionException("This account is not active"));
        TicketComment comment = new TicketComment(
                ticket, author, request.body().strip(), internalNote, Instant.now());
        return CommentResponse.from(commentRepository.save(comment));
    }
}

package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.ai.AiClient;
import com.ayushkumbhar.helpdesk.ai.Triage;
import com.ayushkumbhar.helpdesk.config.AiProperties;
import com.ayushkumbhar.helpdesk.dto.AcceptSuggestionRequest;
import com.ayushkumbhar.helpdesk.dto.AiStatusResponse;
import com.ayushkumbhar.helpdesk.dto.AiSuggestionResponse;
import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.dto.TicketDetailResponse;
import com.ayushkumbhar.helpdesk.entity.AiSuggestion;
import com.ayushkumbhar.helpdesk.entity.Category;
import com.ayushkumbhar.helpdesk.entity.ReviewStatus;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.AiUnavailableException;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.ForbiddenActionException;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.exception.TooManyRequestsException;
import com.ayushkumbhar.helpdesk.repository.AiSuggestionRepository;
import com.ayushkumbhar.helpdesk.repository.CategoryRepository;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The model only proposes. Nothing on a ticket changes until an agent accepts. */
@Service
public class AiSuggestionService {

    private static final int MAX_REPLY_LENGTH = 5000;

    private final AiClient aiClient;
    private final AiProperties properties;
    private final AiSuggestionRepository suggestionRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TicketFinder ticketFinder;
    private final TicketService ticketService;
    private final CommentService commentService;

    public AiSuggestionService(AiClient aiClient, AiProperties properties,
                               AiSuggestionRepository suggestionRepository, CategoryRepository categoryRepository,
                               UserRepository userRepository, TicketFinder ticketFinder,
                               TicketService ticketService, CommentService commentService) {
        this.aiClient = aiClient;
        this.properties = properties;
        this.suggestionRepository = suggestionRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.ticketFinder = ticketFinder;
        this.ticketService = ticketService;
        this.commentService = commentService;
    }

    @Transactional(readOnly = true)
    public AiStatusResponse findStatus(Long ticketId, CurrentUser currentUser) {
        ticketFinder.getVisible(ticketId, currentUser);
        return new AiStatusResponse(properties.enabled(),
                findPending(ticketId).map(AiSuggestionResponse::from).orElse(null));
    }

    /**
     * Not transactional on purpose: the model can take several seconds,
     * and a transaction would hold a database connection for all of that time.
     */
    public AiSuggestionResponse create(Long ticketId, CurrentUser currentUser) {
        if (!properties.enabled()) {
            throw new AiUnavailableException("AI suggestions are not set up on this server");
        }
        Ticket ticket = ticketFinder.getVisible(ticketId, currentUser);
        requireUnfinished(ticket);
        Optional<AiSuggestion> pending = findPending(ticketId);
        if (pending.isPresent()) {
            return AiSuggestionResponse.from(pending.get()); // do not pay for a second answer
        }
        Instant now = Instant.now();
        if (suggestionRepository.countByCreatedAtAfter(now.minus(Duration.ofDays(1))) >= properties.dailyLimit()) {
            throw new TooManyRequestsException("The daily limit for AI suggestions is reached. Try again tomorrow.");
        }

        List<Category> categories = categoryRepository.findByActiveTrueOrderByNameAsc();
        Triage triage = aiClient.triage(ticket.getTitle(), ticket.getDescription(),
                categories.stream().map(Category::getName).toList());
        Category category = categories.stream()
                .filter(candidate -> candidate.getName().equals(triage.category()))
                .findFirst()
                .orElse(null);
        String reply = triage.reply().strip();
        AiSuggestion suggestion = new AiSuggestion(ticket, category, triage.priority(),
                reply.substring(0, Math.min(reply.length(), MAX_REPLY_LENGTH)), properties.model(), now);
        return AiSuggestionResponse.from(suggestionRepository.save(suggestion));
    }

    @Transactional
    public TicketDetailResponse accept(Long suggestionId, AcceptSuggestionRequest request, CurrentUser currentUser) {
        AiSuggestion suggestion = getPending(suggestionId);
        Long ticketId = suggestion.getTicket().getId();
        Ticket ticket = ticketFinder.getVisible(ticketId, currentUser);
        requireUnfinished(ticket);
        Category category = categoryRepository.findById(request.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.categoryId()));
        String reply = request.reply() == null ? "" : request.reply().strip();

        Instant now = Instant.now();
        ReviewStatus decision = isUnchanged(suggestion, category, request, reply)
                ? ReviewStatus.ACCEPTED : ReviewStatus.EDITED;
        suggestion.review(decision, getActiveUser(currentUser.id()), now);
        ticket.changeCategory(category, now);
        ticket.changePriority(request.priority(), now);
        if (!reply.isEmpty()) {
            commentService.add(ticketId, new CreateCommentRequest(reply, false), currentUser);
        }
        return ticketService.findById(ticketId, currentUser);
    }

    @Transactional
    public void reject(Long suggestionId, CurrentUser currentUser) {
        getPending(suggestionId).review(ReviewStatus.REJECTED, getActiveUser(currentUser.id()), Instant.now());
    }

    private Optional<AiSuggestion> findPending(Long ticketId) {
        return suggestionRepository.findFirstByTicketIdAndReviewStatusOrderByIdDesc(ticketId, ReviewStatus.PENDING);
    }

    private AiSuggestion getPending(Long id) {
        AiSuggestion suggestion = suggestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion", id));
        if (suggestion.getReviewStatus() != ReviewStatus.PENDING) {
            throw new ConflictException("Someone has already decided on this suggestion");
        }
        return suggestion;
    }

    private User getActiveUser(Long id) {
        return userRepository.findById(id)
                .filter(User::isActive)
                .orElseThrow(() -> new ForbiddenActionException("This account is not active"));
    }

    private static boolean isUnchanged(AiSuggestion suggestion, Category category,
                                       AcceptSuggestionRequest request, String reply) {
        return suggestion.getSuggestedCategory() != null
                && suggestion.getSuggestedCategory().getId().equals(category.getId())
                && suggestion.getSuggestedPriority() == request.priority()
                && reply.equals(suggestion.getDraftReply());
    }

    private static void requireUnfinished(Ticket ticket) {
        if (ticket.getStatus().isFinal()) {
            throw new ConflictException("This ticket is finished and can no longer be changed");
        }
    }
}

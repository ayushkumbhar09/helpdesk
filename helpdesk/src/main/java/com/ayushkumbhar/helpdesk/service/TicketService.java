package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.dto.CreateTicketRequest;
import com.ayushkumbhar.helpdesk.dto.PageResponse;
import com.ayushkumbhar.helpdesk.dto.StatusHistoryResponse;
import com.ayushkumbhar.helpdesk.dto.TicketDetailResponse;
import com.ayushkumbhar.helpdesk.dto.TicketSummaryResponse;
import com.ayushkumbhar.helpdesk.entity.Category;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.entity.TicketStatusHistory;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.ForbiddenActionException;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.repository.CategoryRepository;
import com.ayushkumbhar.helpdesk.repository.TicketRepository;
import com.ayushkumbhar.helpdesk.repository.TicketStatusHistoryRepository;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketStatusHistoryRepository historyRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TicketFinder ticketFinder;

    public TicketService(TicketRepository ticketRepository, TicketStatusHistoryRepository historyRepository,
                         CategoryRepository categoryRepository, UserRepository userRepository,
                         TicketFinder ticketFinder) {
        this.ticketRepository = ticketRepository;
        this.historyRepository = historyRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.ticketFinder = ticketFinder;
    }

    @Transactional
    public TicketDetailResponse create(CreateTicketRequest request, CurrentUser currentUser) {
        Category category = categoryRepository.findById(request.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.categoryId()));
        User requester = getActiveUser(currentUser.id());
        Instant now = Instant.now();
        Ticket ticket = ticketRepository.save(new Ticket(request.title().strip(), request.description().strip(),
                Priority.MEDIUM, category, requester, now));
        historyRepository.save(new TicketStatusHistory(ticket, null, ticket.getStatus(), requester, now));
        return toDetail(ticket, currentUser);
    }

    /** Staff see every ticket. Everyone else sees only the ones they raised. */
    public PageResponse<TicketSummaryResponse> search(TicketStatus status, Priority priority,
                                                      int page, int size, CurrentUser currentUser) {
        Long requesterId = currentUser.isStaff() ? null : currentUser.id();
        PageRequest newestFirst = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.from(ticketRepository.search(requesterId, status, priority, newestFirst)
                .map(TicketSummaryResponse::from));
    }

    public TicketDetailResponse findById(Long id, CurrentUser currentUser) {
        return toDetail(ticketFinder.getVisible(id, currentUser), currentUser);
    }

    @Transactional
    public TicketDetailResponse changeStatus(Long id, TicketStatus next, CurrentUser currentUser) {
        Ticket ticket = ticketFinder.getVisible(id, currentUser);
        if (!currentUser.isStaff() && next != TicketStatus.CANCELLED) {
            throw new ForbiddenActionException("You can only cancel your own ticket");
        }
        TicketStatus previous = ticket.getStatus();
        Instant now = Instant.now();
        ticket.changeStatus(next, now);
        historyRepository.save(new TicketStatusHistory(
                ticket, previous, next, getActiveUser(currentUser.id()), now));
        return toDetail(ticket, currentUser);
    }

    @Transactional
    public TicketDetailResponse assign(Long id, Long assigneeId, CurrentUser currentUser) {
        Ticket ticket = getUnfinished(id, currentUser);
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResourceNotFoundException("User", assigneeId));
        if (!assignee.canHandleTickets()) {
            throw new ConflictException("Tickets can only be assigned to an active agent or admin");
        }
        ticket.assignTo(assignee, Instant.now());
        return toDetail(ticket, currentUser);
    }

    @Transactional
    public TicketDetailResponse changePriority(Long id, Priority priority, CurrentUser currentUser) {
        Ticket ticket = getUnfinished(id, currentUser);
        ticket.changePriority(priority, Instant.now());
        return toDetail(ticket, currentUser);
    }

    public List<StatusHistoryResponse> findHistory(Long id, CurrentUser currentUser) {
        ticketFinder.getVisible(id, currentUser);
        return historyRepository.findByTicketIdOrderById(id).stream()
                .map(StatusHistoryResponse::from)
                .toList();
    }

    private Ticket getUnfinished(Long id, CurrentUser currentUser) {
        Ticket ticket = ticketFinder.getVisible(id, currentUser);
        if (ticket.getStatus().isFinal()) {
            throw new ConflictException("This ticket is finished and can no longer be changed");
        }
        return ticket;
    }

    /** A token can outlive a deactivated account, so changes check the account again. */
    private User getActiveUser(Long id) {
        return userRepository.findById(id)
                .filter(User::isActive)
                .orElseThrow(() -> new ForbiddenActionException("This account is not active"));
    }

    private static TicketDetailResponse toDetail(Ticket ticket, CurrentUser currentUser) {
        List<TicketStatus> allowed = ticket.getStatus().allowedNext().stream()
                .filter(next -> currentUser.isStaff() || next == TicketStatus.CANCELLED)
                .sorted()
                .toList();
        return TicketDetailResponse.from(ticket, allowed);
    }
}

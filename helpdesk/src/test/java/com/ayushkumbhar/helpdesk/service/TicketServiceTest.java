package com.ayushkumbhar.helpdesk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.dto.CreateTicketRequest;
import com.ayushkumbhar.helpdesk.dto.TicketDetailResponse;
import com.ayushkumbhar.helpdesk.entity.Category;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.entity.TicketStatusHistory;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.ForbiddenActionException;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.repository.CategoryRepository;
import com.ayushkumbhar.helpdesk.repository.TicketCommentRepository;
import com.ayushkumbhar.helpdesk.repository.TicketRepository;
import com.ayushkumbhar.helpdesk.repository.TicketStatusHistoryRepository;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class TicketServiceTest {

    private static final Long TICKET_ID = 10L;
    private static final CurrentUser OWNER = new CurrentUser(1L, Role.USER);
    private static final CurrentUser STRANGER = new CurrentUser(2L, Role.USER);
    private static final CurrentUser AGENT = new CurrentUser(3L, Role.AGENT);

    private final TicketRepository ticketRepository = mock(TicketRepository.class);
    private final TicketStatusHistoryRepository historyRepository = mock(TicketStatusHistoryRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final TicketCommentRepository commentRepository = mock(TicketCommentRepository.class);
    private final TicketFinder ticketFinder = new TicketFinder(ticketRepository);
    private final TicketService ticketService = new TicketService(
            ticketRepository, historyRepository, categoryRepository, userRepository, ticketFinder);
    private final CommentService commentService = new CommentService(commentRepository, userRepository, ticketFinder);

    @BeforeEach
    void setUp() {
        User owner = user(OWNER);
        User stranger = user(STRANGER);
        User agent = user(AGENT);
        Category category = new Category("Network", "Wi-Fi and VPN");
        Ticket ticket = new Ticket("VPN down", "Cannot connect", Priority.MEDIUM, category, owner, Instant.now());

        when(userRepository.findById(OWNER.id())).thenReturn(Optional.of(owner));
        when(userRepository.findById(STRANGER.id())).thenReturn(Optional.of(stranger));
        when(userRepository.findById(AGENT.id())).thenReturn(Optional.of(agent));
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(ticketRepository.findWithDetailsById(TICKET_ID)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void newTicketStartsOpenAndRecordsHistory() {
        TicketDetailResponse created =
                ticketService.create(new CreateTicketRequest(" VPN down ", "Cannot connect", 5L), OWNER);

        assertThat(created.title()).isEqualTo("VPN down");
        assertThat(created.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(created.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(savedHistory().getFromStatus()).isNull();
    }

    @Test
    void usersCannotSeeSomeoneElsesTicket() {
        assertThatThrownBy(() -> ticketService.findById(TICKET_ID, STRANGER))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void ownerCanOnlyCancel() {
        assertThat(ticketService.findById(TICKET_ID, OWNER).allowedNextStatuses())
                .containsExactly(TicketStatus.CANCELLED);
        assertThatThrownBy(() -> ticketService.changeStatus(TICKET_ID, TicketStatus.IN_PROGRESS, OWNER))
                .isInstanceOf(ForbiddenActionException.class);

        assertThat(ticketService.changeStatus(TICKET_ID, TicketStatus.CANCELLED, OWNER).status())
                .isEqualTo(TicketStatus.CANCELLED);
    }

    @Test
    void agentStatusChangeIsRecorded() {
        ticketService.changeStatus(TICKET_ID, TicketStatus.IN_PROGRESS, AGENT);

        TicketStatusHistory entry = savedHistory();
        assertThat(entry.getFromStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(entry.getToStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(entry.getChangedBy().getId()).isEqualTo(AGENT.id());
    }

    @Test
    void ticketsCannotBeAssignedToAPlainUser() {
        assertThatThrownBy(() -> ticketService.assign(TICKET_ID, STRANGER.id(), AGENT))
                .isInstanceOf(ConflictException.class);
        assertThat(ticketService.assign(TICKET_ID, AGENT.id(), AGENT).assignee().id()).isEqualTo(AGENT.id());
    }

    @Test
    void finishedTicketsCannotBeChanged() {
        ticketService.changeStatus(TICKET_ID, TicketStatus.CANCELLED, AGENT);

        assertThatThrownBy(() -> ticketService.changePriority(TICKET_ID, Priority.HIGH, AGENT))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> commentService.add(TICKET_ID, new CreateCommentRequest("Hello", false), OWNER))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void usersCannotWriteInternalNotes() {
        assertThatThrownBy(() -> commentService.add(TICKET_ID, new CreateCommentRequest("Secret", true), OWNER))
                .isInstanceOf(ForbiddenActionException.class);
        verify(commentRepository, never()).save(any());
    }

    private TicketStatusHistory savedHistory() {
        ArgumentCaptor<TicketStatusHistory> captor = ArgumentCaptor.forClass(TicketStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        return captor.getValue();
    }

    private static User user(CurrentUser from) {
        User user = new User("Person " + from.id(), from.id() + "@example.com", "hash", from.role(), Instant.now());
        ReflectionTestUtils.setField(user, "id", from.id());
        return user;
    }
}

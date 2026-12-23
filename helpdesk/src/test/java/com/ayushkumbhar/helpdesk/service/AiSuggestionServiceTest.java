package com.ayushkumbhar.helpdesk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ayushkumbhar.helpdesk.ai.AiClient;
import com.ayushkumbhar.helpdesk.ai.Triage;
import com.ayushkumbhar.helpdesk.config.AiProperties;
import com.ayushkumbhar.helpdesk.dto.AcceptSuggestionRequest;
import com.ayushkumbhar.helpdesk.dto.AiSuggestionResponse;
import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.entity.AiSuggestion;
import com.ayushkumbhar.helpdesk.entity.Category;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.ReviewStatus;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.exception.AiUnavailableException;
import com.ayushkumbhar.helpdesk.exception.ConflictException;
import com.ayushkumbhar.helpdesk.exception.TooManyRequestsException;
import com.ayushkumbhar.helpdesk.repository.AiSuggestionRepository;
import com.ayushkumbhar.helpdesk.repository.CategoryRepository;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AiSuggestionServiceTest {

    private static final CurrentUser AGENT = new CurrentUser(3L, Role.AGENT);
    private static final Long TICKET_ID = 10L;
    private static final Long SUGGESTION_ID = 20L;

    private final AiClient aiClient = mock(AiClient.class);
    private final AiSuggestionRepository suggestionRepository = mock(AiSuggestionRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final TicketFinder ticketFinder = mock(TicketFinder.class);
    private final CommentService commentService = mock(CommentService.class);

    private Category hardware;
    private Category network;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        hardware = category(1L, "Hardware");
        network = category(2L, "Network");
        User agent = new User("Rohan", "rohan@example.com", "hash", Role.AGENT, Instant.now());
        ticket = new Ticket("VPN down", "Cannot connect", Priority.MEDIUM, hardware, agent, Instant.now());
        ReflectionTestUtils.setField(ticket, "id", TICKET_ID);

        when(ticketFinder.getVisible(TICKET_ID, AGENT)).thenReturn(ticket);
        when(userRepository.findById(AGENT.id())).thenReturn(Optional.of(agent));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(network));
        when(categoryRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(hardware, network));
        when(aiClient.triage(any(), any(), any())).thenReturn(new Triage("Network", Priority.HIGH, " Hello "));
        when(suggestionRepository.save(any(AiSuggestion.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void aSuggestionIsStoredButTheTicketStaysTheSame() {
        AiSuggestionResponse created = service("key").create(TICKET_ID, AGENT);

        assertThat(created.categoryId()).isEqualTo(2L);
        assertThat(created.priority()).isEqualTo(Priority.HIGH);
        assertThat(created.reply()).isEqualTo("Hello");
        assertThat(ticket.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(ticket.getCategory()).isSameAs(hardware);
    }

    @Test
    void theModelIsNotCalledWithoutAKeyOrOverTheLimit() {
        assertThatThrownBy(() -> service("").create(TICKET_ID, AGENT)).isInstanceOf(AiUnavailableException.class);

        when(suggestionRepository.countByCreatedAtAfter(any())).thenReturn(5L);
        assertThatThrownBy(() -> service("key").create(TICKET_ID, AGENT))
                .isInstanceOf(TooManyRequestsException.class);
        verify(aiClient, never()).triage(any(), any(), any());
    }

    @Test
    void aWaitingSuggestionIsReused() {
        when(suggestionRepository.findFirstByTicketIdAndReviewStatusOrderByIdDesc(TICKET_ID, ReviewStatus.PENDING))
                .thenReturn(Optional.of(suggestion()));

        assertThat(service("key").create(TICKET_ID, AGENT).reply()).isEqualTo("Hello");
        verify(aiClient, never()).triage(any(), any(), any());
    }

    @Test
    void acceptingAppliesTheValuesAndSendsTheReply() {
        AiSuggestion suggestion = stored();

        service("key").accept(SUGGESTION_ID, new AcceptSuggestionRequest(2L, Priority.HIGH, "Hello"), AGENT);

        assertThat(suggestion.getReviewStatus()).isEqualTo(ReviewStatus.ACCEPTED);
        assertThat(ticket.getCategory()).isSameAs(network);
        assertThat(ticket.getPriority()).isEqualTo(Priority.HIGH);
        verify(commentService).add(eq(TICKET_ID), eq(new CreateCommentRequest("Hello", false)), eq(AGENT));
    }

    @Test
    void aChangedValueCountsAsEditedAndAnEmptyReplyIsNotSent() {
        AiSuggestion suggestion = stored();

        service("key").accept(SUGGESTION_ID, new AcceptSuggestionRequest(2L, Priority.LOW, " "), AGENT);

        assertThat(suggestion.getReviewStatus()).isEqualTo(ReviewStatus.EDITED);
        verify(commentService, never()).add(any(), any(), any());
    }

    @Test
    void aDecisionIsFinal() {
        AiSuggestion suggestion = stored();
        service("key").reject(SUGGESTION_ID, AGENT);

        assertThat(suggestion.getReviewStatus()).isEqualTo(ReviewStatus.REJECTED);
        assertThatThrownBy(() -> service("key").reject(SUGGESTION_ID, AGENT)).isInstanceOf(ConflictException.class);
    }

    private AiSuggestionService service(String apiKey) {
        return new AiSuggestionService(aiClient, new AiProperties("https://ai.example.com", apiKey, "test-model", 5),
                suggestionRepository, categoryRepository, userRepository, ticketFinder,
                mock(TicketService.class), commentService);
    }

    private AiSuggestion stored() {
        AiSuggestion suggestion = suggestion();
        when(suggestionRepository.findById(SUGGESTION_ID)).thenReturn(Optional.of(suggestion));
        return suggestion;
    }

    private AiSuggestion suggestion() {
        return new AiSuggestion(ticket, network, Priority.HIGH, "Hello", "test-model", Instant.now());
    }

    private static Category category(Long id, String name) {
        Category category = new Category(name, name);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }
}

package com.ayushkumbhar.helpdesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.ayushkumbhar.helpdesk.dto.AcceptSuggestionRequest;
import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.dto.CreateTicketRequest;
import com.ayushkumbhar.helpdesk.entity.AiSuggestion;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.repository.AiSuggestionRepository;
import com.ayushkumbhar.helpdesk.repository.CategoryRepository;
import com.ayushkumbhar.helpdesk.repository.TicketRepository;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import com.ayushkumbhar.helpdesk.service.AiSuggestionService;
import com.ayushkumbhar.helpdesk.service.CategoryService;
import com.ayushkumbhar.helpdesk.service.CommentService;
import com.ayushkumbhar.helpdesk.service.DashboardService;
import com.ayushkumbhar.helpdesk.service.TicketService;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts the whole app against real MySQL. Each test is rolled back, so no data is left behind.
 * Runs in CI, or locally with DB_INTEGRATION=true while MySQL is up.
 */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_INTEGRATION", matches = "true")
class HelpdeskApplicationTests {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AiSuggestionService suggestionService;

    @Autowired
    private AiSuggestionRepository suggestionRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void appStartsWithSeedData() {
        assertThat(categoryService.findActive()).isNotEmpty();
        assertThat(userRepository.existsByRole(Role.ADMIN)).isTrue();
        assertThat(userRepository.existsByEmail("demo.agent@helpdesk.demo")).isTrue();
    }

    @Test
    void aTicketCanBeRaisedAssignedAndResolved() {
        CurrentUser user = signUp("requester", Role.USER);
        CurrentUser agent = signUp("agent", Role.AGENT);
        Long categoryId = categoryService.findActive().getFirst().id();

        Long id = ticketService.create(new CreateTicketRequest("VPN down", "Cannot connect", categoryId), user).id();
        ticketService.assign(id, agent.id(), agent);
        ticketService.changeStatus(id, TicketStatus.IN_PROGRESS, agent);
        commentService.add(id, new CreateCommentRequest("Checking the gateway", true), agent);
        commentService.add(id, new CreateCommentRequest("Please try again", null), agent);
        ticketService.changeStatus(id, TicketStatus.RESOLVED, agent);
        entityManager.flush();
        entityManager.clear();

        assertThat(ticketService.findById(id, user).status()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticketService.findHistory(id, agent)).hasSize(3);
        assertThat(commentService.findAll(id, agent)).hasSize(2);
        assertThat(commentService.findAll(id, user)).hasSize(1);
        assertThat(ticketService.search(null, null, 0, 20, user).totalItems()).isEqualTo(1);
        assertThat(ticketService.search(TicketStatus.OPEN, null, 0, 20, user).totalItems()).isZero();
        assertThat(dashboardService.summary().ticketsByStatus().get(TicketStatus.RESOLVED)).isPositive();
        assertThat(dashboardService.summary().averageResolutionHours()).isNotNull();
    }

    @Test
    void anAcceptedSuggestionChangesTheTicket() {
        CurrentUser user = signUp("requester", Role.USER);
        CurrentUser agent = signUp("agent", Role.AGENT);
        Long categoryId = categoryService.findActive().getLast().id();
        Long ticketId = ticketService.create(
                new CreateTicketRequest("VPN down", "Cannot connect", categoryId), user).id();
        Long suggestionId = suggestionRepository.save(new AiSuggestion(
                ticketRepository.getReferenceById(ticketId), categoryRepository.getReferenceById(categoryId),
                Priority.HIGH, "Which network are you on?", "test-model", Instant.now())).getId();
        long usedBefore = dashboardService.summary().aiUsed();
        entityManager.flush();
        entityManager.clear();

        assertThat(suggestionService.findStatus(ticketId, agent).pending().id()).isEqualTo(suggestionId);
        suggestionService.accept(suggestionId,
                new AcceptSuggestionRequest(categoryId, Priority.HIGH, "Which network are you on?"), agent);
        entityManager.flush();
        entityManager.clear();

        assertThat(ticketService.findById(ticketId, user).priority()).isEqualTo(Priority.HIGH);
        assertThat(commentService.findAll(ticketId, user)).hasSize(1);
        assertThat(suggestionService.findStatus(ticketId, agent).pending()).isNull();
        assertThat(dashboardService.summary().aiUsed()).isEqualTo(usedBefore + 1);
        assertThat(dashboardService.summary().activeByPriority().get(Priority.HIGH)).isPositive();
        assertThat(dashboardService.summary().activeByCategory()).isNotEmpty();
    }

    private CurrentUser signUp(String name, Role role) {
        User user = userRepository.save(new User(name, name + "@integration.test", "hash", role, Instant.now()));
        return new CurrentUser(user.getId(), role);
    }
}

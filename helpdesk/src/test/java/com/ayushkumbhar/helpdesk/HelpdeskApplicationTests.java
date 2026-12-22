package com.ayushkumbhar.helpdesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.dto.CreateTicketRequest;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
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

    private CurrentUser signUp(String name, Role role) {
        User user = userRepository.save(new User(name, name + "@integration.test", "hash", role, Instant.now()));
        return new CurrentUser(user.getId(), role);
    }
}

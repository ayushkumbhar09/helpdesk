package com.ayushkumbhar.helpdesk.config;

import com.ayushkumbhar.helpdesk.dto.CategoryResponse;
import com.ayushkumbhar.helpdesk.dto.CreateCommentRequest;
import com.ayushkumbhar.helpdesk.dto.CreateTicketRequest;
import com.ayushkumbhar.helpdesk.entity.Priority;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.entity.User;
import com.ayushkumbhar.helpdesk.repository.UserRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import com.ayushkumbhar.helpdesk.service.CategoryService;
import com.ayushkumbhar.helpdesk.service.CommentService;
import com.ayushkumbhar.helpdesk.service.TicketService;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates two shared demo accounts and a few sample tickets, once.
 * The password is public on purpose: the sign-in page uses it for its demo buttons.
 * There is no demo admin, so visitors cannot change roles or categories.
 */
@Component
@ConditionalOnProperty("app.demo.enabled")
public class DemoDataSeeder implements ApplicationRunner {

    private static final String USER_EMAIL = "demo.user@helpdesk.demo";
    private static final String AGENT_EMAIL = "demo.agent@helpdesk.demo";
    private static final String PASSWORD = "demo-password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryService categoryService;
    private final TicketService ticketService;
    private final CommentService commentService;

    public DemoDataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                          CategoryService categoryService, TicketService ticketService,
                          CommentService commentService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryService = categoryService;
        this.ticketService = ticketService;
        this.commentService = commentService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail(USER_EMAIL)) {
            return;
        }
        CurrentUser employee = createAccount("Demo Employee", USER_EMAIL, Role.USER);
        CurrentUser agent = createAccount("Demo Agent", AGENT_EMAIL, Role.AGENT);

        Long monitor = raise(employee, "Hardware", "Second monitor for the design desk",
                "The new design desk needs a 24-inch monitor with an HDMI cable.");
        ticketService.assign(monitor, agent.id(), agent);
        ticketService.changePriority(monitor, Priority.LOW, agent);
        ticketService.changeStatus(monitor, TicketStatus.IN_PROGRESS, agent);
        reply(monitor, agent, "A monitor from stock is now on your desk. Please check it.");
        ticketService.changeStatus(monitor, TicketStatus.RESOLVED, agent);

        Long scanner = raise(employee, "Hardware", "Barcode scanner at the dispatch gate not reading labels",
                "It beeps but nothing appears on screen. Trucks are waiting, so we type every number by hand.");
        ticketService.assign(scanner, agent.id(), agent);
        ticketService.changePriority(scanner, Priority.CRITICAL, agent);
        ticketService.changeStatus(scanner, TicketStatus.IN_PROGRESS, agent);
        commentService.add(scanner, new CreateCommentRequest(
                "The scanner works on another PC, so the USB port is the likely fault.", true), agent);
        reply(scanner, agent, "I'm bringing a spare scanner to the gate now.");

        Long mailbox = raise(employee, "Access", "Cannot open the shared accounts mailbox",
                "Outlook says I do not have permission. I could open it last week.");
        ticketService.assign(mailbox, agent.id(), agent);
        ticketService.changeStatus(mailbox, TicketStatus.IN_PROGRESS, agent);
        reply(mailbox, agent, "Which name is shown in the error message?");
        ticketService.changeStatus(mailbox, TicketStatus.WAITING_ON_USER, agent);

        raise(employee, "Network", "VPN disconnects every few minutes",
                "It started this morning. I have restarted twice and tried another network.");
    }

    private CurrentUser createAccount(String name, String email, Role role) {
        User user = userRepository.save(
                new User(name, email, passwordEncoder.encode(PASSWORD), role, Instant.now()));
        return new CurrentUser(user.getId(), role);
    }

    private Long raise(CurrentUser employee, String categoryName, String title, String description) {
        List<CategoryResponse> categories = categoryService.findActive();
        Long categoryId = categories.stream()
                .filter(category -> category.name().equals(categoryName))
                .findFirst()
                .orElseGet(categories::getFirst)
                .id();
        return ticketService.create(new CreateTicketRequest(title, description, categoryId), employee).id();
    }

    private void reply(Long ticketId, CurrentUser agent, String body) {
        commentService.add(ticketId, new CreateCommentRequest(body, false), agent);
    }
}

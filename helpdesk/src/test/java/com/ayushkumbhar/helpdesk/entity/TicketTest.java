package com.ayushkumbhar.helpdesk.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ayushkumbhar.helpdesk.exception.InvalidStatusTransitionException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TicketTest {

    private static final Instant T0 = Instant.parse("2026-01-01T09:00:00Z");
    private static final Instant T1 = T0.plusSeconds(3600);
    private static final Instant T2 = T1.plusSeconds(3600);

    private final Ticket ticket = new Ticket("VPN down", "Cannot connect since morning", Priority.HIGH,
            new Category("Network", "Wi-Fi and VPN"), user(Role.USER), T0);

    @Test
    void newTicketIsOpenAndUnassigned() {
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getAssignee()).isNull();
    }

    @Test
    void resolvingRecordsTheTimeAndReopeningClearsIt() {
        ticket.changeStatus(TicketStatus.IN_PROGRESS, T1);
        ticket.changeStatus(TicketStatus.RESOLVED, T2);
        assertThat(ticket.getResolvedAt()).isEqualTo(T2);

        ticket.changeStatus(TicketStatus.IN_PROGRESS, T2);
        assertThat(ticket.getResolvedAt()).isNull();
    }

    @Test
    void openTicketCannotJumpToClosed() {
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED, T1))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @ParameterizedTest
    @EnumSource(TicketStatus.class)
    void closedAndCancelledAreFinal(TicketStatus next) {
        assertThat(TicketStatus.CLOSED.canMoveTo(next)).isFalse();
        assertThat(TicketStatus.CANCELLED.canMoveTo(next)).isFalse();
    }

    @Test
    void onlyAgentsAndAdminsCanBeAssigned() {
        assertThatThrownBy(() -> ticket.assignTo(user(Role.USER), T1))
                .isInstanceOf(IllegalArgumentException.class);

        User agent = user(Role.AGENT);
        ticket.assignTo(agent, T1);
        assertThat(ticket.getAssignee()).isSameAs(agent);
    }

    private static User user(Role role) {
        return new User("Test Person", role + "@example.com", "hash", role, T0);
    }
}

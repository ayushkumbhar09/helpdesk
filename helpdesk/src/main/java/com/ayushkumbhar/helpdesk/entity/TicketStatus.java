package com.ayushkumbhar.helpdesk.entity;

import java.util.Set;

/** The ticket lifecycle. The rules live here so that no caller can skip them. */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    WAITING_ON_USER,
    RESOLVED,
    CLOSED,
    CANCELLED;

    public Set<TicketStatus> allowedNext() {
        return switch (this) {
            case OPEN -> Set.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> Set.of(WAITING_ON_USER, RESOLVED);
            case WAITING_ON_USER -> Set.of(IN_PROGRESS, RESOLVED);
            case RESOLVED -> Set.of(IN_PROGRESS, CLOSED);
            case CLOSED, CANCELLED -> Set.of();
        };
    }

    /** Closed and cancelled tickets cannot change any more. */
    public boolean isFinal() {
        return allowedNext().isEmpty();
    }

    public boolean canMoveTo(TicketStatus next) {
        return allowedNext().contains(next);
    }
}

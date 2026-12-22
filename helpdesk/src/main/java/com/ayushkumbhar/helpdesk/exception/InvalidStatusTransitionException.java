package com.ayushkumbhar.helpdesk.exception;

import com.ayushkumbhar.helpdesk.entity.TicketStatus;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(TicketStatus from, TicketStatus to) {
        super("A ticket cannot move from " + from + " to " + to);
    }
}

package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.entity.Ticket;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.repository.TicketRepository;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import org.springframework.stereotype.Component;

/** The one place that decides who may see a ticket. */
@Component
public class TicketFinder {

    private final TicketRepository ticketRepository;

    public TicketFinder(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    /** Someone else's ticket gives 404, not 403, so ids cannot be probed. */
    public Ticket getVisible(Long ticketId, CurrentUser currentUser) {
        return ticketRepository.findWithDetailsById(ticketId)
                .filter(ticket -> currentUser.isStaff()
                        || ticket.getRequester().getId().equals(currentUser.id()))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
    }
}

package com.ayushkumbhar.helpdesk.service;

import com.ayushkumbhar.helpdesk.dto.DashboardResponse;
import com.ayushkumbhar.helpdesk.entity.TicketStatus;
import com.ayushkumbhar.helpdesk.repository.TicketRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final List<TicketStatus> ACTIVE =
            List.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, TicketStatus.WAITING_ON_USER);
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);

    private final TicketRepository ticketRepository;

    public DashboardService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public DashboardResponse summary() {
        Map<TicketStatus, Long> byStatus = new EnumMap<>(TicketStatus.class);
        for (TicketStatus status : TicketStatus.values()) {
            byStatus.put(status, 0L); // SQL returns no row for a status with no tickets
        }
        ticketRepository.countByStatus().forEach(row -> byStatus.put(row.getStatus(), row.getTotal()));

        BigDecimal minutes = ticketRepository.averageResolutionMinutes();
        BigDecimal hours = minutes == null ? null : minutes.divide(MINUTES_PER_HOUR, 1, RoundingMode.HALF_UP);
        return new DashboardResponse(byStatus, ticketRepository.countByAssigneeIsNullAndStatusIn(ACTIVE), hours);
    }
}

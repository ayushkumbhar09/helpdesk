package com.ayushkumbhar.helpdesk.repository;

import com.ayushkumbhar.helpdesk.entity.AiSuggestion;
import com.ayushkumbhar.helpdesk.entity.ReviewStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiSuggestionRepository extends JpaRepository<AiSuggestion, Long> {

    @EntityGraph(attributePaths = "suggestedCategory")
    Optional<AiSuggestion> findFirstByTicketIdAndReviewStatusOrderByIdDesc(Long ticketId, ReviewStatus status);

    long countByCreatedAtAfter(Instant start);

    long countByReviewStatusIn(Collection<ReviewStatus> statuses);
}

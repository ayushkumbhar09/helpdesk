package com.ayushkumbhar.helpdesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** What the model proposed. It is kept apart from the ticket, which only an agent can change. */
@Entity
@Table(name = "AiSuggestions")
public class AiSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", updatable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_category_id", updatable = false)
    private Category suggestedCategory;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "suggested_priority", length = 20, updatable = false)
    private Priority suggestedPriority;

    @Column(name = "draft_reply", columnDefinition = "text", updatable = false)
    private String draftReply;

    @Column(name = "model_name", nullable = false, length = 100, updatable = false)
    private String modelName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "review_status", nullable = false, length = 20)
    private ReviewStatus reviewStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Required by JPA. */
    protected AiSuggestion() {
    }

    public AiSuggestion(Ticket ticket, Category suggestedCategory, Priority suggestedPriority,
                        String draftReply, String modelName, Instant createdAt) {
        this.ticket = ticket;
        this.suggestedCategory = suggestedCategory;
        this.suggestedPriority = suggestedPriority;
        this.draftReply = draftReply;
        this.modelName = modelName;
        this.reviewStatus = ReviewStatus.PENDING;
        this.createdAt = createdAt;
    }

    public void review(ReviewStatus decision, User reviewer, Instant now) {
        reviewStatus = decision;
        reviewedBy = reviewer;
        reviewedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public Category getSuggestedCategory() {
        return suggestedCategory;
    }

    public Priority getSuggestedPriority() {
        return suggestedPriority;
    }

    public String getDraftReply() {
        return draftReply;
    }

    public String getModelName() {
        return modelName;
    }

    public ReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

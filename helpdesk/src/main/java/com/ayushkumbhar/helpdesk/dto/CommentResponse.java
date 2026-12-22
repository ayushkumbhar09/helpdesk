package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.TicketComment;
import java.time.Instant;

public record CommentResponse(
        Long id, PersonResponse author, String body, boolean internalNote, Instant createdAt) {

    public static CommentResponse from(TicketComment comment) {
        return new CommentResponse(comment.getId(), PersonResponse.from(comment.getAuthor()),
                comment.getBody(), comment.isInternalNote(), comment.getCreatedAt());
    }
}

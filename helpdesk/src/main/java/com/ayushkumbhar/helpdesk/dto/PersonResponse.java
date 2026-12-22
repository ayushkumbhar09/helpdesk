package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.User;

/** The little that other people may see about a user. */
public record PersonResponse(Long id, String fullName) {

    /** Returns null for null, because a ticket may have no assignee. */
    public static PersonResponse from(User user) {
        return user == null ? null : new PersonResponse(user.getId(), user.getFullName());
    }
}

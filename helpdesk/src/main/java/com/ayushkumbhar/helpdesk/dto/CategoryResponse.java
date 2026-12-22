package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Category;

/** What the API returns. Keeps the database entity out of the public contract. */
public record CategoryResponse(Long id, String name, String description, boolean active) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(), category.getName(), category.getDescription(), category.isActive());
    }
}

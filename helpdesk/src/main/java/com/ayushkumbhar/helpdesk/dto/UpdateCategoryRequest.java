package com.ayushkumbhar.helpdesk.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** PATCH request: a field left out (null) is not changed. */
public record UpdateCategoryRequest(
        @Size(max = 60) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
        @Size(max = 255) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String description,
        Boolean active) {
}

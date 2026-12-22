package com.ayushkumbhar.helpdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank @Size(max = 60) String name,
        @NotBlank @Size(max = 255) String description) {
}

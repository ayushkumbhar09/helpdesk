package com.ayushkumbhar.helpdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** internalNote may be left out, which means false. */
public record CreateCommentRequest(@NotBlank @Size(max = 5000) String body, Boolean internalNote) {
}

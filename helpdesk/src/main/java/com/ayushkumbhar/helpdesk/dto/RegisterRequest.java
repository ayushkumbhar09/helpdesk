package com.ayushkumbhar.helpdesk.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * There is no role field on purpose: nobody can register themselves as an admin.
 * BCrypt accepts at most 72 bytes, so the password is limited to 72 ASCII characters.
 */
public record RegisterRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotNull
        @Size(min = 12, max = 72)
        @Pattern(regexp = "\\p{ASCII}*", message = "must use standard keyboard characters")
        String password) {
}

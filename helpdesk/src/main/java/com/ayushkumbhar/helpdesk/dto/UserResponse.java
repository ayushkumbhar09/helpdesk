package com.ayushkumbhar.helpdesk.dto;

import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.entity.User;

/** Never includes the password hash. */
public record UserResponse(Long id, String fullName, String email, Role role, boolean active) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.isActive());
    }
}

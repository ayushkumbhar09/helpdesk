package com.ayushkumbhar.helpdesk.security;

import com.ayushkumbhar.helpdesk.entity.Role;
import org.springframework.security.oauth2.jwt.Jwt;

/** The signed-in user, read from a verified token. */
public record CurrentUser(Long id, Role role) {

    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(Long.valueOf(jwt.getSubject()), Role.valueOf(jwt.getClaimAsString("role")));
    }

    /** Agents and admins work on tickets. Everyone else sees only their own. */
    public boolean isStaff() {
        return role == Role.AGENT || role == Role.ADMIN;
    }
}

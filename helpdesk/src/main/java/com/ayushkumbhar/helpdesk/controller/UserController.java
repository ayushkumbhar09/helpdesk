package com.ayushkumbhar.helpdesk.controller;

import com.ayushkumbhar.helpdesk.dto.ChangeActiveRequest;
import com.ayushkumbhar.helpdesk.dto.ChangeRoleRequest;
import com.ayushkumbhar.helpdesk.dto.PageResponse;
import com.ayushkumbhar.helpdesk.dto.PersonResponse;
import com.ayushkumbhar.helpdesk.dto.UserResponse;
import com.ayushkumbhar.helpdesk.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.findById(currentUserId(jwt));
    }

    @GetMapping
    public PageResponse<UserResponse> findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return userService.findAll(page, size);
    }

    @GetMapping("/agents")
    public List<PersonResponse> findAgents() {
        return userService.findAgents();
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return userService.changeRole(id, request.role(), currentUserId(jwt));
    }

    @PatchMapping("/{id}/active")
    public UserResponse changeActive(@PathVariable Long id, @Valid @RequestBody ChangeActiveRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return userService.changeActive(id, request.active(), currentUserId(jwt));
    }

    private static Long currentUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

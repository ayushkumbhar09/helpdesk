package com.ayushkumbhar.helpdesk.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ayushkumbhar.helpdesk.config.SecurityConfig;
import com.ayushkumbhar.helpdesk.dto.CategoryResponse;
import com.ayushkumbhar.helpdesk.dto.UserResponse;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.exception.InvalidCredentialsException;
import com.ayushkumbhar.helpdesk.exception.ResourceNotFoundException;
import com.ayushkumbhar.helpdesk.security.TokenService;
import com.ayushkumbhar.helpdesk.service.AuthService;
import com.ayushkumbhar.helpdesk.service.CategoryService;
import com.ayushkumbhar.helpdesk.service.UserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Uses the real security rules and real signed tokens. Services are mocked, so no database is needed. */
@WebMvcTest({AuthController.class, CategoryController.class, UserController.class})
@Import({SecurityConfig.class, TokenService.class})
class ApiSecurityTest {

    private static final String NEW_CATEGORY = """
            {"name": "Printing", "description": "Printers and toner"}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private UserService userService;

    @Test
    void anyoneCanListCategories() throws Exception {
        when(categoryService.findActive())
                .thenReturn(List.of(new CategoryResponse(1L, "Network", "Wi-Fi and VPN", true)));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Network"));
    }

    @Test
    void hiddenCategoriesAreForAdmins() throws Exception {
        mockMvc.perform(get("/api/v1/categories/all")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/categories/all").header(HttpHeaders.AUTHORIZATION, bearer(Role.AGENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/categories/all").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void unknownCategoryReturns404() throws Exception {
        when(categoryService.findById(99L)).thenThrow(new ResourceNotFoundException("Category", 99L));

        mockMvc.perform(get("/api/v1/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Category 99 was not found"));
    }

    @Test
    void creatingACategoryNeedsAnAdmin() throws Exception {
        when(categoryService.create(any()))
                .thenReturn(new CategoryResponse(6L, "Printing", "Printers and toner", true));

        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(NEW_CATEGORY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(NEW_CATEGORY)
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(NEW_CATEGORY)
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isCreated());
    }

    @Test
    void usersCanReadThemselvesButNotTheUserList() throws Exception {
        when(userService.findById(7L))
                .thenReturn(new UserResponse(7L, "Asha", "asha@example.com", Role.USER, true));

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.com"));
        mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void aTamperedTokenIsRejected() throws Exception {
        String[] parts = bearer(Role.USER).split("\\.");
        String forged = parts[0] + "." + parts[1] + "." + new StringBuilder(parts[2]).reverse();

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidRegistrationListsEachBadField() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName": "Asha", "email": "not-an-email", "password": "short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void failedLoginReturns401() throws Exception {
        when(authService.login(any(), any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "asha@example.com", "password": "wrong-password"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is incorrect"));
    }

    private String bearer(Role role) {
        return "Bearer " + tokenService.createToken(7L, role).accessToken();
    }
}

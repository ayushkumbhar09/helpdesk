package com.ayushkumbhar.helpdesk.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ayushkumbhar.helpdesk.config.SecurityConfig;
import com.ayushkumbhar.helpdesk.entity.Role;
import com.ayushkumbhar.helpdesk.security.CurrentUser;
import com.ayushkumbhar.helpdesk.security.TokenService;
import com.ayushkumbhar.helpdesk.service.AiSuggestionService;
import com.ayushkumbhar.helpdesk.service.CommentService;
import com.ayushkumbhar.helpdesk.service.DashboardService;
import com.ayushkumbhar.helpdesk.service.TicketService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({TicketController.class, DashboardController.class, AiSuggestionController.class})
@Import({SecurityConfig.class, TokenService.class})
class TicketApiSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private CommentService commentService;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private AiSuggestionService suggestionService;

    @Test
    void ticketsNeedALogin() throws Exception {
        mockMvc.perform(get("/api/v1/tickets")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/tickets/1/history", "/api/v1/tickets/1/ai-suggestions",
            "/api/v1/dashboard/summary"})
    void staffPagesAreClosedToUsers(String path) throws Exception {
        mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(Role.AGENT)))
                .andExpect(status().isOk());
    }

    @Test
    void usersCannotAssignTickets() throws Exception {
        mockMvc.perform(patch("/api/v1/tickets/1/assignee").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"assigneeId": 7}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyStaffCanUseAiSuggestions() throws Exception {
        mockMvc.perform(post("/api/v1/tickets/1/ai-suggestions").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/ai-suggestions/1/reject").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tickets/1/ai-suggestions").header(HttpHeaders.AUTHORIZATION, bearer(Role.AGENT)))
                .andExpect(status().isCreated());
    }

    @Test
    void aTicketIsCreatedForTheSignedInUser() throws Exception {
        mockMvc.perform(post("/api/v1/tickets").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"title": "VPN down", "description": "Cannot connect", "categoryId": 3}"""))
                .andExpect(status().isCreated());

        verify(ticketService).create(any(), eq(new CurrentUser(7L, Role.USER)));
    }

    @Test
    void badInputReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/tickets").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"title": " "}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.categoryId").exists());
        mockMvc.perform(get("/api/v1/tickets?status=UNKNOWN").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/tickets?size=1000").header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isBadRequest());
    }

    private String bearer(Role role) {
        return "Bearer " + tokenService.createToken(7L, role).accessToken();
    }
}

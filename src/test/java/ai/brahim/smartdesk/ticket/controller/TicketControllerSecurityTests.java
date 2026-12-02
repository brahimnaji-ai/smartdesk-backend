package ai.brahim.smartdesk.ticket.controller;

import ai.brahim.smartdesk.security.config.SecurityConfiguration;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.domain.UserCredentials;
import ai.brahim.smartdesk.security.service.DatabaseUserDetailsService;
import ai.brahim.smartdesk.ticket.domain.TicketStatus;
import ai.brahim.smartdesk.ticket.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
@Import(SecurityConfiguration.class)
class TicketControllerSecurityTests {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TicketService ticketService;

    @MockitoBean
    AuthenticationManager authenticationManager;

    @MockitoBean
    DatabaseUserDetailsService userDetailsService;

    @Test
    void employeeCanCreateTicket() throws Exception {
        when(ticketService.create(any(), eq("Printer issue"), eq("Paper is jammed")))
                .thenReturn(new TicketService.TicketView(51L, 7L, null, null, "Printer issue", "Paper is jammed",
                        null, TicketStatus.OPEN, null, OffsetDateTime.now(), null, null));

        mockMvc.perform(post("/api/tickets").with(user(principal(7, "EMPLOYEE"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Printer issue\",\"description\":\"Paper is jammed\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value(51))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void technicianCannotCreateEmployeeTicket() throws Exception {
        mockMvc.perform(post("/api/tickets").with(user(principal(12, "TECHNICIAN"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Printer issue\",\"description\":\"Paper is jammed\"}"))
                .andExpect(status().isForbidden());

        verify(ticketService, never()).create(any(), any(), any());
    }

    @Test
    void invalidTicketBodyIsRejectedBeforeServiceCall() throws Exception {
        mockMvc.perform(post("/api/tickets").with(user(principal(7, "EMPLOYEE"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \",\"description\":\"Paper is jammed\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verify(ticketService, never()).create(any(), any(), any());
    }

    private static SecurityUser principal(long id, String role) {
        return new SecurityUser(new UserCredentials(id, "user@example.test", "hash", role, true, false));
    }
}

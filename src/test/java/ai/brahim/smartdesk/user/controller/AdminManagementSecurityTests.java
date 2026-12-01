package ai.brahim.smartdesk.user.controller;

import ai.brahim.smartdesk.category.controller.AdminCategoryController;
import ai.brahim.smartdesk.category.service.CategoryManagementService;
import ai.brahim.smartdesk.security.config.SecurityConfiguration;
import ai.brahim.smartdesk.security.service.DatabaseUserDetailsService;
import ai.brahim.smartdesk.security.service.PasswordChangeService;
import ai.brahim.smartdesk.shared.web.ApiExceptionHandler;
import ai.brahim.smartdesk.user.service.UserManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AdminUserController.class, AdminCategoryController.class})
@Import({SecurityConfiguration.class, ApiExceptionHandler.class})
class AdminManagementSecurityTests {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserManagementService userManagementService;

    @MockitoBean
    CategoryManagementService categoryManagementService;

    @MockitoBean
    DatabaseUserDetailsService databaseUserDetailsService;

    @MockitoBean
    PasswordChangeService passwordChangeService;

    @Test
    void unauthenticatedCallerCannotManageUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedEmployeeCannotManageCategories() throws Exception {
        mockMvc.perform(get("/api/admin/categories").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorCanAccessManagementRoutes() throws Exception {
        when(userManagementService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/users").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}


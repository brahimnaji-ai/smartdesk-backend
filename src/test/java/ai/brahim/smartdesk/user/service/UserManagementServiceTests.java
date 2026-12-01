package ai.brahim.smartdesk.user.service;

import ai.brahim.smartdesk.security.persistence.UserCredentialsRepository;
import ai.brahim.smartdesk.security.service.SessionRevocationService;
import ai.brahim.smartdesk.shared.web.AdminOperationException;
import ai.brahim.smartdesk.user.domain.UserEntity;
import ai.brahim.smartdesk.user.repository.JdbcUserManagementRepository;
import ai.brahim.smartdesk.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserManagementServiceTests {
    private UserRepository users;
    private JdbcUserManagementRepository jdbcUsers;
    private UserCredentialsRepository credentials;
    private PasswordEncoder encoder;
    private TemporaryPasswordGenerator passwordGenerator;
    private SessionRevocationService sessions;
    private EntityManager entityManager;
    private UserManagementService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        jdbcUsers = mock(JdbcUserManagementRepository.class);
        credentials = mock(UserCredentialsRepository.class);
        encoder = mock(PasswordEncoder.class);
        passwordGenerator = mock(TemporaryPasswordGenerator.class);
        sessions = mock(SessionRevocationService.class);
        entityManager = mock(EntityManager.class);
        service = new UserManagementService(users, jdbcUsers, credentials, encoder, passwordGenerator, sessions, entityManager);
    }

    @Test
    void rejectsInvalidRoleSpecializationPairsBeforeCallingOracle() {
        assertThrows(AdminOperationException.class, () -> service.create(1L, "x@example.test", "TECHNICIAN", null));
        assertThrows(AdminOperationException.class, () -> service.create(1L, "x@example.test", "EMPLOYEE", 4L));
        assertThrows(AdminOperationException.class, () -> service.create(1L, "x@example.test", "UNKNOWN", null));
        verifyNoInteractions(jdbcUsers, passwordGenerator);
    }

    @Test
    void blocksEmployeeDeactivationPendingHumanPolicyDecision() {
        UserEntity employee = mock(UserEntity.class);
        when(employee.getRole()).thenReturn("EMPLOYEE");
        when(users.findById(9L)).thenReturn(Optional.of(employee));

        AdminOperationException exception = assertThrows(AdminOperationException.class,
                () -> service.deactivate(1L, 9L));

        assertEquals("EMPLOYEE_DEACTIVATION_UNRESOLVED", exception.getCode());
        verifyNoInteractions(jdbcUsers, sessions);
    }

    @Test
    void callsOracleDeactivationThenSchedulesSessionRevocation() {
        UserEntity technician = mock(UserEntity.class);
        when(technician.getRole()).thenReturn("TECHNICIAN");
        when(users.findById(9L)).thenReturn(Optional.of(technician));

        service.deactivate(1L, 9L);

        verify(jdbcUsers).deactivateUser(1L, 9L);
        verify(sessions).invalidateSessionsForUserAfterCommit(9L);
    }

    @Test
    void accountCreationUsesPlsqlAndReturnsTemporaryCredentialOnlyOnce() {
        UserEntity created = mock(UserEntity.class);
        when(passwordGenerator.generate()).thenReturn("temporary-password-123456");
        when(encoder.encode("temporary-password-123456")).thenReturn("bcrypt-hash");
        when(jdbcUsers.createUser(1L, "user@example.test", "bcrypt-hash", "TECHNICIAN", 5L)).thenReturn(11L);
        when(users.findById(11L)).thenReturn(Optional.of(created));
        when(created.getUserId()).thenReturn(11L);
        when(created.getEmail()).thenReturn("user@example.test");
        when(created.getRole()).thenReturn("TECHNICIAN");
        when(created.getActive()).thenReturn("Y");
        when(created.getMustChangePassword()).thenReturn("Y");
        when(created.getSpecializationCategoryId()).thenReturn(5L);

        UserManagementService.CreatedUser result = service.create(1L, " USER@EXAMPLE.TEST ", "TECHNICIAN", 5L);

        assertEquals("temporary-password-123456", result.temporaryPassword());
        assertTrue(result.user().mustChangePassword());
        verify(jdbcUsers).createUser(1L, "user@example.test", "bcrypt-hash", "TECHNICIAN", 5L);
    }
}


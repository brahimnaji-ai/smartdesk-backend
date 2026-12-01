package ai.brahim.smartdesk.user.service;

import ai.brahim.smartdesk.security.persistence.UserCredentialsRepository;
import ai.brahim.smartdesk.security.service.SessionRevocationService;
import ai.brahim.smartdesk.shared.web.AdminOperationException;
import ai.brahim.smartdesk.user.domain.UserEntity;
import ai.brahim.smartdesk.user.repository.JdbcUserManagementRepository;
import ai.brahim.smartdesk.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserManagementService {
    private final UserRepository userRepository;
    private final JdbcUserManagementRepository jdbcUserManagementRepository;
    private final UserCredentialsRepository credentialsRepository;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordGenerator temporaryPasswordGenerator;
    private final SessionRevocationService sessionRevocationService;
    private final EntityManager entityManager;

    public UserManagementService(UserRepository userRepository,
                                 JdbcUserManagementRepository jdbcUserManagementRepository,
                                 UserCredentialsRepository credentialsRepository,
                                 PasswordEncoder passwordEncoder,
                                 TemporaryPasswordGenerator temporaryPasswordGenerator,
                                 SessionRevocationService sessionRevocationService,
                                 EntityManager entityManager) {
        this.userRepository = userRepository;
        this.jdbcUserManagementRepository = jdbcUserManagementRepository;
        this.credentialsRepository = credentialsRepository;
        this.passwordEncoder = passwordEncoder;
        this.temporaryPasswordGenerator = temporaryPasswordGenerator;
        this.sessionRevocationService = sessionRevocationService;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<UserView> findAll() {
        return userRepository.findAll().stream().map(UserView::from).toList();
    }

    @Transactional(readOnly = true)
    public UserView findById(Long userId) {
        return userRepository.findById(userId).map(UserView::from)
                .orElseThrow(() -> new AdminOperationException("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND));
    }

    @Transactional
    public CreatedUser create(Long actorId, String email, String role, Long specializationCategoryId) {
        if (!List.of("EMPLOYEE", "TECHNICIAN", "ADMIN").contains(role) ||
                ("TECHNICIAN".equals(role) != (specializationCategoryId != null))) {
            throw new AdminOperationException("INVALID_ROLE_SPECIALIZATION",
                    "A technician requires one specialization; other roles cannot have one", HttpStatus.BAD_REQUEST);
        }
        String temporaryPassword = temporaryPasswordGenerator.generate();
        Long userId = jdbcUserManagementRepository.createUser(actorId, normalizeEmail(email),
                passwordEncoder.encode(temporaryPassword), role, specializationCategoryId);
        entityManager.clear();
        UserView user = userRepository.findById(userId).map(UserView::from)
                .orElseThrow(() -> new IllegalStateException("Created user was not visible in the transaction"));
        return new CreatedUser(user, temporaryPassword);
    }

    @Transactional
    public UserView updateEmail(Long actorId, Long userId, String email) {
        jdbcUserManagementRepository.updateEmail(actorId, userId, normalizeEmail(email));
        entityManager.clear();
        sessionRevocationService.invalidateSessionsForUserAfterCommit(userId);
        return findById(userId);
    }

    @Transactional
    public void changeSpecialization(Long actorId, Long userId, Long categoryId) {
        jdbcUserManagementRepository.changeSpecialization(actorId, userId, categoryId);
        entityManager.clear();
    }

    @Transactional
    public void deactivate(Long actorId, Long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AdminOperationException("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND));
        if ("EMPLOYEE".equals(user.getRole())) {
            throw new AdminOperationException("EMPLOYEE_DEACTIVATION_UNRESOLVED",
                    "Employee deactivation is blocked until its policy is approved", HttpStatus.CONFLICT);
        }
        jdbcUserManagementRepository.deactivateUser(actorId, userId);
        entityManager.clear();
        sessionRevocationService.invalidateSessionsForUserAfterCommit(userId);
    }

    @Transactional
    public void activate(Long actorId, Long userId) {
        jdbcUserManagementRepository.activateUser(actorId, userId);
        entityManager.clear();
    }

    @Transactional
    public String resetPassword(Long userId) {
        String temporaryPassword = temporaryPasswordGenerator.generate();
        if (!credentialsRepository.resetPassword(userId, passwordEncoder.encode(temporaryPassword))) {
            throw new AdminOperationException("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND);
        }
        entityManager.clear();
        sessionRevocationService.invalidateSessionsForUserAfterCommit(userId);
        return temporaryPassword;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public record UserView(Long userId, String email, String role, boolean active,
                           boolean mustChangePassword, Long specializationCategoryId) {
        static UserView from(UserEntity user) {
            return new UserView(user.getUserId(), user.getEmail(), user.getRole(),
                    "Y".equals(user.getActive()), "Y".equals(user.getMustChangePassword()),
                    user.getSpecializationCategoryId());
        }
    }

    public record CreatedUser(UserView user, String temporaryPassword) { }
}


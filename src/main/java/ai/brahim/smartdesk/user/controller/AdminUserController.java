package ai.brahim.smartdesk.user.controller;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.user.service.UserManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@Validated
public class AdminUserController {
    private final UserManagementService userManagementService;

    public AdminUserController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    List<UserManagementService.UserView> list() {
        return userManagementService.findAll();
    }

    @GetMapping("/{userId}")
    UserManagementService.UserView get(@PathVariable Long userId) {
        return userManagementService.findById(userId);
    }

    @PostMapping
    ResponseEntity<CreatedUserResponse> create(@AuthenticationPrincipal SecurityUser actor,
                                                @Valid @RequestBody CreateUserRequest request) {
        UserManagementService.CreatedUser created = userManagementService.create(actor.userId(), request.email(),
                request.role(), request.specializationCategoryId());
        CreatedUserResponse response = CreatedUserResponse.from(created);
        return ResponseEntity.created(URI.create("/api/admin/users/" + created.user().userId())).body(response);
    }

    @PatchMapping("/{userId}")
    UserManagementService.UserView updateEmail(@AuthenticationPrincipal SecurityUser actor,
                                                @PathVariable Long userId,
                                                @Valid @RequestBody UpdateEmailRequest request) {
        return userManagementService.updateEmail(actor.userId(), userId, request.email());
    }

    @PutMapping("/{userId}/specialization")
    ResponseEntity<Void> changeSpecialization(@AuthenticationPrincipal SecurityUser actor,
                                               @PathVariable Long userId,
                                               @Valid @RequestBody SpecializationRequest request) {
        userManagementService.changeSpecialization(actor.userId(), userId, request.categoryId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{userId}/activate")
    ResponseEntity<Void> activate(@AuthenticationPrincipal SecurityUser actor, @PathVariable Long userId) {
        userManagementService.activate(actor.userId(), userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{userId}/deactivate")
    ResponseEntity<Void> deactivate(@AuthenticationPrincipal SecurityUser actor, @PathVariable Long userId) {
        userManagementService.deactivate(actor.userId(), userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{userId}/password-reset")
    PasswordResetResponse resetPassword(@PathVariable Long userId) {
        return new PasswordResetResponse(userId, userManagementService.resetPassword(userId), true);
    }

    public record CreateUserRequest(@NotBlank @Email @Size(max = 254) String email,
                                    @NotBlank @Pattern(regexp = "EMPLOYEE|TECHNICIAN|ADMIN") String role,
                                    Long specializationCategoryId) { }

    public record UpdateEmailRequest(@NotBlank @Email @Size(max = 254) String email) { }

    public record SpecializationRequest(@NotNull Long categoryId) { }

    public record CreatedUserResponse(UserManagementService.UserView user, String temporaryPassword) {
        static CreatedUserResponse from(UserManagementService.CreatedUser created) {
            return new CreatedUserResponse(created.user(), created.temporaryPassword());
        }
    }

    public record PasswordResetResponse(Long userId, String temporaryPassword, boolean mustChangePassword) { }
}


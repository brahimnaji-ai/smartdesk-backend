package ai.brahim.smartdesk.security.controller;

import ai.brahim.smartdesk.security.domain.SecurityUser;
import ai.brahim.smartdesk.security.service.PasswordChangeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;
    private final PasswordChangeService passwordChangeService;

    public AuthController(AuthenticationManager authenticationManager,
                          SessionAuthenticationStrategy sessionAuthenticationStrategy,
                          SecurityContextRepository securityContextRepository,
                          PasswordChangeService passwordChangeService) {
        this.authenticationManager = authenticationManager;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.securityContextRepository = securityContextRepository;
        this.passwordChangeService = passwordChangeService;
    }

    @GetMapping("/csrf")
    CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest login,
                            HttpServletRequest request, HttpServletResponse response) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(login.email(), login.password()));
            request.getSession(true);
            sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);
            return ResponseEntity.ok(SessionResponse.from((SecurityUser) authentication.getPrincipal()));
        } catch (BadCredentialsException | DisabledException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(java.util.Map.of("error", "Invalid email or password"));
        }
    }

    @GetMapping("/session")
    SessionResponse session(Authentication authentication) {
        return SessionResponse.from((SecurityUser) authentication.getPrincipal());
    }

    @PostMapping("/password")
    SessionResponse changePassword(@Valid @RequestBody PasswordChangeRequest password,
                                   Authentication authentication,
                                   HttpServletRequest request, HttpServletResponse response) {
        SecurityUser updated = passwordChangeService.changePassword(
                (SecurityUser) authentication.getPrincipal(), password.currentPassword(), password.newPassword());
        UsernamePasswordAuthenticationToken updatedAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                updated, null, updated.getAuthorities());
        updatedAuthentication.setDetails(authentication.getDetails());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(updatedAuthentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return SessionResponse.from(updated);
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<?> invalidCurrentPassword() {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Current password is invalid"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> invalidPassword() {
        return ResponseEntity.badRequest().body(java.util.Map.of("error",
                "New password must differ from the current password and contain at least 12 characters and at most 72 UTF-8 bytes"));
    }

    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Size(max = 72) String password) { }

    public record PasswordChangeRequest(@NotBlank @Size(max = 72) String currentPassword,
                                        @NotBlank @Size(min = 12, max = 72) String newPassword) { }

    public record SessionResponse(Long userId, String email, String role, boolean mustChangePassword) {
        static SessionResponse from(SecurityUser user) {
            return new SessionResponse(user.userId(), user.email(), user.role(), user.mustChangePassword());
        }
    }

    public record CsrfResponse(String headerName, String token) { }
}


package ai.brahim.smartdesk.notification.controller;

import ai.brahim.smartdesk.notification.domain.NotificationReadStatus;
import ai.brahim.smartdesk.notification.domain.NotificationView;
import ai.brahim.smartdesk.notification.service.NotificationService;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@Validated
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    Page<NotificationView> list(@AuthenticationPrincipal SecurityUser actor,
                                @RequestParam(required = false) NotificationReadStatus readStatus,
                                @RequestParam(defaultValue = "0") @Min(0) int page,
                                @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notificationService.listMine(actor, readStatus, page, size);
    }

    @PutMapping("/{notificationId}/read")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'TECHNICIAN', 'ADMIN')")
    ResponseEntity<Void> markRead(@AuthenticationPrincipal SecurityUser actor,
                                  @PathVariable @Positive Long notificationId) {
        notificationService.markRead(actor, notificationId);
        return ResponseEntity.noContent().build();
    }
}

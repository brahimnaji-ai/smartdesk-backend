package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationReadStatus;
import ai.brahim.smartdesk.notification.domain.NotificationView;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private static final int MAX_PAGE_SIZE = 100;
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public Page<NotificationView> listMine(SecurityUser actor, NotificationReadStatus readStatus,
                                           int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        var pageable = PageRequest.of(page, size);
        var results = readStatus == null
                ? notificationRepository.findAllByRecipientUserIdOrderByCreatedAtDescNotificationIdDesc(
                        actor.userId(), pageable)
                : notificationRepository.findAllByRecipientUserIdAndReadStatusOrderByCreatedAtDescNotificationIdDesc(
                        actor.userId(), readStatus.name(), pageable);
        return results.map(NotificationView::from);
    }

    @Transactional
    public void markRead(SecurityUser actor, long notificationId) {
        if (notificationRepository.markAsRead(notificationId, actor.userId()) > 0) return;
        if (notificationRepository.existsByNotificationIdAndRecipientUserId(notificationId, actor.userId())) return;
        throw new NotificationNotFoundException();
    }
}

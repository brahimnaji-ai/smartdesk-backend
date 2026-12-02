package ai.brahim.smartdesk.notification.service;

import ai.brahim.smartdesk.notification.domain.NotificationEntity;
import ai.brahim.smartdesk.notification.domain.TicketNotificationEvent;
import ai.brahim.smartdesk.notification.repository.NotificationRepository;
import ai.brahim.smartdesk.user.domain.UserEntity;
import ai.brahim.smartdesk.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
class NotificationCreatorTests {
    private final NotificationRepository notifications = mock(NotificationRepository.class);

    @Test
    void creationNotifiesOnlyActiveAdministratorsAndReusesOccurrenceId() {
        UserRepository users = mock(UserRepository.class);
        UserEntity admin1 = user(1L);
        UserEntity admin2 = user(2L);
        when(users.findAllByRoleAndActiveOrderByUserIdAsc("ADMIN", "Y"))
                .thenReturn(List.of(admin1, admin2));
        TicketCreatedNotificationCreator creator = new TicketCreatedNotificationCreator(notifications, users);

        creator.createFor(event(TicketNotificationEvent.Type.TICKET_CREATED, 7L, null, null, 7L));

        ArgumentCaptor<Iterable<NotificationEntity>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(notifications).saveAll(saved.capture());
        List<NotificationEntity> rows = asList(saved.getValue());
        assertEquals(List.of(1L, 2L), rows.stream().map(NotificationEntity::getRecipientUserId).toList());
        assertEquals("stable-event-id", rows.getFirst().getEventId());
        assertEquals("TICKET_CREATED", rows.getFirst().getEventType());
    }

    @Test
    void reassignmentNotifiesBothTechniciansButAssignmentNotifiesOnlyNewTechnician() {
        TicketAssignmentNotificationCreator creator = new TicketAssignmentNotificationCreator(notifications);
        creator.createFor(event(TicketNotificationEvent.Type.TICKET_ASSIGNED, null, 20L, null, 1L));
        creator.createFor(event(TicketNotificationEvent.Type.TICKET_REASSIGNED, null, 30L, 20L, 1L));

        ArgumentCaptor<Iterable<NotificationEntity>> saved = ArgumentCaptor.forClass(Iterable.class);
        org.mockito.Mockito.verify(notifications, org.mockito.Mockito.times(2)).saveAll(saved.capture());
        List<Iterable<NotificationEntity>> batches = saved.getAllValues();
        assertEquals(List.of(20L), asList(batches.get(0)).stream().map(NotificationEntity::getRecipientUserId).toList());
        assertEquals(List.of(30L, 20L), asList(batches.get(1)).stream().map(NotificationEntity::getRecipientUserId).toList());
    }

    @Test
    void commentNotifiesOtherTicketParticipantsAndNeverNotifiesTheAuthor() {
        CommentAddedNotificationCreator creator = new CommentAddedNotificationCreator(notifications);
        when(notifications.existsByEventIdAndRecipientUserId("stable-event-id", 20L)).thenReturn(false);
        creator.createFor(event(TicketNotificationEvent.Type.COMMENT_ADDED, 10L, 20L, null, 10L));

        ArgumentCaptor<Iterable<NotificationEntity>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(notifications).saveAll(saved.capture());
        assertEquals(List.of(20L), asList(saved.getValue()).stream()
                .map(NotificationEntity::getRecipientUserId).toList());
        verify(notifications).existsByEventIdAndRecipientUserId("stable-event-id", 20L);
    }

    @Test
    void commentOnUnassignedTicketDoesNotCreateNotificationForItsAuthor() {
        CommentAddedNotificationCreator creator = new CommentAddedNotificationCreator(notifications);
        creator.createFor(event(TicketNotificationEvent.Type.COMMENT_ADDED, 10L, null, null, 10L));

        verify(notifications, never()).saveAll(org.mockito.ArgumentMatchers.anyIterable());
    }

    @Test
    void lifecycleCreatorsTargetTheEmployeeOrAssignedTechnician() {
        TicketOwnerNotificationCreator ownerCreator = new TicketOwnerNotificationCreator(notifications);
        ownerCreator.createFor(event(TicketNotificationEvent.Type.TICKET_RESOLVED, 10L, 20L, null, 20L));
        AssignedTechnicianNotificationCreator technicianCreator = new AssignedTechnicianNotificationCreator(notifications);
        technicianCreator.createFor(event(TicketNotificationEvent.Type.TICKET_REJECTED, 10L, 20L, null, 10L));

        ArgumentCaptor<Iterable<NotificationEntity>> saved = ArgumentCaptor.forClass(Iterable.class);
        org.mockito.Mockito.verify(notifications, org.mockito.Mockito.times(2)).saveAll(saved.capture());
        assertEquals(List.of(10L), asList(saved.getAllValues().get(0)).stream()
                .map(NotificationEntity::getRecipientUserId).toList());
        assertEquals(List.of(20L), asList(saved.getAllValues().get(1)).stream()
                .map(NotificationEntity::getRecipientUserId).toList());
    }

    private static UserEntity user(long id) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(id);
        return user;
    }

    private static TicketNotificationEvent event(TicketNotificationEvent.Type type, Long owner, Long assigned,
                                                  Long previous, Long actor) {
        return new TicketNotificationEvent(42, "stable-event-id", type, owner, assigned, previous, actor);
    }

    private static List<NotificationEntity> asList(Iterable<NotificationEntity> entities) {
        List<NotificationEntity> rows = new ArrayList<>();
        entities.forEach(rows::add);
        return rows;
    }
}

package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.notification.NotificationEvent;
import co.jinear.core.model.enumtype.notification.NotificationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/notification_event_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/notification_event_repository_revert.sql")
class NotificationEventRepositoryTest extends BaseJpaTest {

    @Autowired
    private NotificationEventRepository notificationEventRepository;

    @Test
    void should_list_account_notifications_newest_first_without_excluded_types_and_deleted_ones() {
        Page<NotificationEvent> page = notificationEventRepository.findAllByWorkspaceIdAndAccountIdAndNotificationTypeIsNotInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-workspace", "jpa-account", List.of(NotificationType.MESSAGING_NEW_MESSAGE_THREAD), PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(NotificationEvent::getNotificationEventId)
                .containsExactly("jpa-notification-new", "jpa-notification-old", "jpa-notification-other-project", "jpa-notification-read");
    }

    @Test
    void should_list_only_the_project_notifications() {
        Page<NotificationEvent> page = notificationEventRepository.findAllByWorkspaceIdAndProjectIdAndAccountIdAndNotificationTypeIsNotInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-workspace", "jpa-project", "jpa-account", List.of(NotificationType.MESSAGING_NEW_MESSAGE_THREAD), PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(NotificationEvent::getNotificationEventId)
                .containsExactly("jpa-notification-new", "jpa-notification-old", "jpa-notification-read");
    }

    @Test
    void should_count_unread_notifications_of_the_account_without_deleted_ones() {
        Long unread = notificationEventRepository.countAllByWorkspaceIdAndAccountIdAndIsReadAndPassiveIdIsNull("jpa-workspace", "jpa-account", Boolean.FALSE);
        Long read = notificationEventRepository.countAllByWorkspaceIdAndAccountIdAndIsReadAndPassiveIdIsNull("jpa-workspace", "jpa-account", Boolean.TRUE);

        assertThat(unread).isEqualTo(4L);
        assertThat(read).isEqualTo(1L);
    }

    @Test
    void should_mark_only_older_notifications_of_the_account_as_read() {
        Date before = Date.from(LocalDateTime.of(2026, 1, 1, 10, 0, 30).atZone(ZoneId.systemDefault()).toInstant());

        notificationEventRepository.updateAllBeforeAsRead("jpa-account", "jpa-workspace", before);

        assertThat(isRead("jpa-notification-old")).isTrue();
        assertThat(isRead("jpa-notification-new")).isTrue();
        assertThat(isRead("jpa-notification-message")).isFalse();
        assertThat(isRead("jpa-notification-deleted")).isFalse();
        assertThat(isRead("jpa-notification-other-account")).isFalse();
    }

    @Test
    void should_mark_only_older_notifications_of_the_project_as_read() {
        Date before = Date.from(LocalDateTime.of(2026, 1, 1, 10, 0, 30).atZone(ZoneId.systemDefault()).toInstant());

        notificationEventRepository.updateAllFromProjectBeforeAsRead("jpa-account", "jpa-workspace", "jpa-project", before);

        assertThat(isRead("jpa-notification-old")).isTrue();
        assertThat(isRead("jpa-notification-new")).isTrue();
        assertThat(isRead("jpa-notification-other-project")).isFalse();
        assertThat(isRead("jpa-notification-message")).isFalse();
    }

    private boolean isRead(String notificationEventId) {
        NotificationEvent event = testEntityManager.find(NotificationEvent.class, notificationEventId);
        return event.getIsRead();
    }
}

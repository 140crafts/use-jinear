package co.jinear.core.converter.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notification.NotificationEventDto;
import co.jinear.core.model.entity.notification.NotificationEvent;
import co.jinear.core.model.enumtype.notification.NotificationEventState;
import co.jinear.core.model.enumtype.notification.NotificationType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationEventDtoConverterTest extends BaseTest {

    private final NotificationEventDtoConverter converter = Mappers.getMapper(NotificationEventDtoConverter.class);

    @Test
    void should_map() {
        NotificationEvent notificationEvent = new NotificationEvent();
        notificationEvent.setNotificationEventId("event-1");
        notificationEvent.setAccountId("account-1");
        notificationEvent.setTaskId("task-1");
        notificationEvent.setIsRead(Boolean.TRUE);
        notificationEvent.setEventState(NotificationEventState.SENT);
        notificationEvent.setNotificationType(NotificationType.TASK_NEW_COMMENT);
        notificationEvent.setTitle("Title");
        notificationEvent.setText("Text");
        notificationEvent.setLaunchUrl("https://app.example/task");

        NotificationEventDto result = converter.convert(notificationEvent);

        assertThat(result.getNotificationEventId()).isEqualTo("event-1");
        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getIsRead()).isTrue();
        assertThat(result.getEventState()).isEqualTo(NotificationEventState.SENT);
        assertThat(result.getNotificationType()).isEqualTo(NotificationType.TASK_NEW_COMMENT);
        assertThat(result.getTitle()).isEqualTo("Title");
        assertThat(result.getText()).isEqualTo("Text");
        assertThat(result.getLaunchUrl()).isEqualTo("https://app.example/task");
    }
}

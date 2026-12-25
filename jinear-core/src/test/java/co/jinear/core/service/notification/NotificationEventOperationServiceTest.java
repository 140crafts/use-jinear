package co.jinear.core.service.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.notification.NotificationEvent;
import co.jinear.core.model.enumtype.notification.NotificationEventState;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.repository.NotificationEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationEventOperationServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private NotificationEventRepository notificationEventRepository;

    private NotificationEventOperationService notificationEventOperationService;

    @BeforeEach
    void setUp() {
        notificationEventOperationService = new NotificationEventOperationService(notificationEventRepository);
    }

    @Test
    void should_save_unread_initialized_event_with_every_field_of_the_send_vo() {
        NotificationSendVo sendVo = new NotificationSendVo();
        sendVo.setAccountId(ACCOUNT_ID);
        sendVo.setSenderSessionId("session-1");
        sendVo.setWorkspaceId(WORKSPACE_ID);
        sendVo.setProjectId(PROJECT_ID);
        sendVo.setTaskId("task-1");
        sendVo.setThreadId("thread-1");
        sendVo.setTitle("Title");
        sendVo.setText("Text");
        sendVo.setLaunchUrl("https://app.example/task");
        sendVo.setNotificationType(NotificationType.TASK_INITIALIZED);
        sendVo.setIsSilent(Boolean.FALSE);
        NotificationEvent saved = new NotificationEvent();
        when(notificationEventRepository.save(any(NotificationEvent.class))).thenReturn(saved);

        NotificationEvent result = notificationEventOperationService.initialize(sendVo);

        ArgumentCaptor<NotificationEvent> captor = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(notificationEventRepository).save(captor.capture());
        NotificationEvent event = captor.getValue();
        assertThat(result).isSameAs(saved);
        assertThat(event.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(event.getSenderSessionId()).isEqualTo("session-1");
        assertThat(event.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(event.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(event.getTaskId()).isEqualTo("task-1");
        assertThat(event.getThreadId()).isEqualTo("thread-1");
        assertThat(event.getTitle()).isEqualTo("Title");
        assertThat(event.getText()).isEqualTo("Text");
        assertThat(event.getLaunchUrl()).isEqualTo("https://app.example/task");
        assertThat(event.getNotificationType()).isEqualTo(NotificationType.TASK_INITIALIZED);
        assertThat(event.getIsRead()).isFalse();
        assertThat(event.getIsSilent()).isFalse();
        assertThat(event.getEventState()).isEqualTo(NotificationEventState.INITIALIZED);
    }

    @Test
    void should_save_event_as_silent_when_silent_flag_is_missing() {
        NotificationSendVo sendVo = new NotificationSendVo();
        sendVo.setAccountId(ACCOUNT_ID);
        when(notificationEventRepository.save(any(NotificationEvent.class))).thenReturn(new NotificationEvent());

        notificationEventOperationService.initialize(sendVo);

        ArgumentCaptor<NotificationEvent> captor = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(notificationEventRepository).save(captor.capture());
        assertThat(captor.getValue().getIsSilent()).isTrue();
    }

    @Test
    void should_save_the_new_event_state() {
        NotificationEvent notificationEvent = new NotificationEvent();
        notificationEvent.setEventState(NotificationEventState.INITIALIZED);

        notificationEventOperationService.updateEventState(notificationEvent, NotificationEventState.SENT);

        assertThat(notificationEvent.getEventState()).isEqualTo(NotificationEventState.SENT);
        verify(notificationEventRepository).save(notificationEvent);
    }

    @Test
    void should_mark_workspace_notifications_as_read_before_now() {
        Date startedAt = new Date();

        notificationEventOperationService.updateAllAsRead(ACCOUNT_ID, WORKSPACE_ID);

        ArgumentCaptor<Date> captor = ArgumentCaptor.forClass(Date.class);
        verify(notificationEventRepository).updateAllBeforeAsRead(eq(ACCOUNT_ID), eq(WORKSPACE_ID), captor.capture());
        assertThat(captor.getValue()).isAfterOrEqualTo(new Date(startedAt.getTime() - 1000));
    }

    @Test
    void should_mark_project_notifications_as_read_before_now() {
        Date startedAt = new Date();

        notificationEventOperationService.updateAllAsRead(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        ArgumentCaptor<Date> captor = ArgumentCaptor.forClass(Date.class);
        verify(notificationEventRepository).updateAllFromProjectBeforeAsRead(eq(ACCOUNT_ID), eq(WORKSPACE_ID), eq(PROJECT_ID), captor.capture());
        assertThat(captor.getValue()).isAfterOrEqualTo(new Date(startedAt.getTime() - 1000));
    }
}

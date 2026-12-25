package co.jinear.core.service.notification.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notification.NotificationMessageExternalDataDto;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.notification.NotificationMessageVo;
import co.jinear.core.service.notification.client.expo.ExpoPushNotificationApiClient;
import co.jinear.core.service.notification.client.expo.request.ExpoPushNotificationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

class ExpoNotificationDeliveryStrategyTest extends BaseTest {

    @Mock
    private ExpoPushNotificationApiClient expoPushNotificationApiClient;

    private ExpoNotificationDeliveryStrategy expoNotificationDeliveryStrategy;

    @BeforeEach
    void setUp() {
        expoNotificationDeliveryStrategy = new ExpoNotificationDeliveryStrategy(expoPushNotificationApiClient);
    }

    @Test
    void should_report_expo_as_provider_type() {
        NotificationProviderType result = expoNotificationDeliveryStrategy.getProviderType();

        assertThat(result).isEqualTo(NotificationProviderType.EXPO);
    }

    @Test
    void should_send_request_with_target_title_body_and_every_data_entry() {
        NotificationMessageVo message = buildMessage();

        expoNotificationDeliveryStrategy.send(message);

        ArgumentCaptor<ExpoPushNotificationRequest> captor = ArgumentCaptor.forClass(ExpoPushNotificationRequest.class);
        verify(expoPushNotificationApiClient).sendPushNotification(captor.capture());
        ExpoPushNotificationRequest request = captor.getValue();
        assertThat(request.getTo()).isEqualTo("expo-token");
        assertThat(request.getTitle()).isEqualTo("Title");
        assertThat(request.getBody()).isEqualTo("Text");
        assertThat(request.getData())
                .containsEntry("launchUrl", "https://app.example/task")
                .containsEntry("workspaceId", "workspace-1")
                .containsEntry("projectId", "project-1")
                .containsEntry("taskId", "task-1")
                .containsEntry("taskTag", "JIT-1")
                .containsEntry("notificationType", "TASK_INITIALIZED")
                .containsEntry("senderSessionInfoId", "sender-session")
                .containsEntry("targetSessionInfoId", "target-session");
    }

    @Test
    void should_leave_out_data_entries_that_are_missing() {
        NotificationMessageVo message = new NotificationMessageVo();
        message.setTitle("Title");
        message.setText("Text");
        NotificationTargetDto target = new NotificationTargetDto();
        target.setExternalTargetId("expo-token");
        message.setTarget(target);

        expoNotificationDeliveryStrategy.send(message);

        ArgumentCaptor<ExpoPushNotificationRequest> captor = ArgumentCaptor.forClass(ExpoPushNotificationRequest.class);
        verify(expoPushNotificationApiClient).sendPushNotification(captor.capture());
        assertThat(captor.getValue().getData()).isEmpty();
        assertThat(captor.getValue().getTo()).isEqualTo("expo-token");
    }

    private NotificationMessageVo buildMessage() {
        NotificationMessageExternalDataDto data = new NotificationMessageExternalDataDto();
        data.setWorkspaceId("workspace-1");
        data.setProjectId("project-1");
        data.setTaskId("task-1");
        data.setTaskTag("JIT-1");
        data.setNotificationType(NotificationType.TASK_INITIALIZED);
        data.setSenderSessionId("sender-session");
        NotificationTargetDto target = new NotificationTargetDto();
        target.setExternalTargetId("expo-token");
        target.setSessionInfoId("target-session");
        NotificationMessageVo message = new NotificationMessageVo();
        message.setTitle("Title");
        message.setText("Text");
        message.setLaunchUrl("https://app.example/task");
        message.setTarget(target);
        message.setData(data);
        return message;
    }
}

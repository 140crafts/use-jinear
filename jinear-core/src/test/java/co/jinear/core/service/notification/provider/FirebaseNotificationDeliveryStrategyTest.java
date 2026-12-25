package co.jinear.core.service.notification.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notification.NotificationMessageExternalDataDto;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.notification.NotificationMessageVo;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FirebaseNotificationDeliveryStrategyTest extends BaseTest {

    @Mock
    private FirebaseMessaging firebaseMessaging;

    private FirebaseNotificationDeliveryStrategy firebaseNotificationDeliveryStrategy;

    @BeforeEach
    void setUp() {
        firebaseNotificationDeliveryStrategy = new FirebaseNotificationDeliveryStrategy();
    }

    @Test
    void should_report_firebase_as_provider_type() {
        NotificationProviderType result = firebaseNotificationDeliveryStrategy.getProviderType();

        assertThat(result).isEqualTo(NotificationProviderType.FIREBASE);
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_send_message_with_token_notification_and_data() throws Exception {
        NotificationMessageVo message = buildMessage();
        try (MockedStatic<FirebaseMessaging> firebaseStatic = mockStatic(FirebaseMessaging.class)) {
            firebaseStatic.when(FirebaseMessaging::getInstance).thenReturn(firebaseMessaging);
            when(firebaseMessaging.send(any(Message.class))).thenReturn("message-id");

            firebaseNotificationDeliveryStrategy.send(message);

            ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
            verify(firebaseMessaging).send(captor.capture());
            Message sent = captor.getValue();
            Map<String, String> data = (Map<String, String>) ReflectionTestUtils.getField(sent, "data");
            Notification notification = (Notification) ReflectionTestUtils.getField(sent, "notification");
            Object webpushConfig = ReflectionTestUtils.getField(sent, "webpushConfig");
            assertThat(ReflectionTestUtils.getField(sent, "token")).isEqualTo("firebase-token");
            assertThat(notification).isNotNull();
            assertThat(webpushConfig).isNotNull();
            assertThat(data)
                    .containsEntry("launchUrl", "https://app.example/task")
                    .containsEntry("workspaceId", "workspace-1")
                    .containsEntry("projectId", "project-1")
                    .containsEntry("taskId", "task-1")
                    .containsEntry("taskTag", "JIT-1")
                    .containsEntry("notificationType", "TASK_INITIALIZED")
                    .containsEntry("senderSessionInfoId", "sender-session")
                    .containsEntry("targetSessionInfoId", "target-session");
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_send_message_without_web_push_config_when_launch_url_is_missing() throws Exception {
        NotificationMessageVo message = buildMessage();
        message.setLaunchUrl(null);
        try (MockedStatic<FirebaseMessaging> firebaseStatic = mockStatic(FirebaseMessaging.class)) {
            firebaseStatic.when(FirebaseMessaging::getInstance).thenReturn(firebaseMessaging);
            when(firebaseMessaging.send(any(Message.class))).thenReturn("message-id");

            firebaseNotificationDeliveryStrategy.send(message);

            ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
            verify(firebaseMessaging).send(captor.capture());
            Map<String, String> data = (Map<String, String>) ReflectionTestUtils.getField(captor.getValue(), "data");
            assertThat(ReflectionTestUtils.getField(captor.getValue(), "webpushConfig")).isNull();
            assertThat(data).doesNotContainKey("launchUrl");
        }
    }

    @Test
    void should_swallow_firebase_messaging_failure() throws Exception {
        NotificationMessageVo message = buildMessage();
        FirebaseMessagingException failure = mock(FirebaseMessagingException.class);
        try (MockedStatic<FirebaseMessaging> firebaseStatic = mockStatic(FirebaseMessaging.class)) {
            firebaseStatic.when(FirebaseMessaging::getInstance).thenReturn(firebaseMessaging);
            when(firebaseMessaging.send(any(Message.class))).thenThrow(failure);

            assertThatCode(() -> firebaseNotificationDeliveryStrategy.send(message))
                    .doesNotThrowAnyException();

            verify(firebaseMessaging).send(any(Message.class));
        }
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
        target.setExternalTargetId("firebase-token");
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

package co.jinear.core.service.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.auth.NotSupportedAuthStrategyException;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.entity.notification.NotificationEvent;
import co.jinear.core.model.enumtype.notification.NotificationEventState;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.notification.NotificationMessageVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.notification.provider.NotificationDeliveryStrategy;
import co.jinear.core.service.notification.provider.NotificationDeliveryStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotificationCreateServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String SENDER_SESSION_ID = "session-1";

    @Mock
    private NotificationTargetRetrieveService notificationTargetRetrieveService;
    @Mock
    private NotificationEventOperationService notificationEventOperationService;
    @Mock
    private NotificationDeliveryStrategyFactory notificationDeliveryStrategyFactory;
    @Mock
    private NotificationDeliveryStrategy firebaseStrategy;

    private NotificationCreateService notificationCreateService;

    @BeforeEach
    void setUp() {
        notificationCreateService = new NotificationCreateService(
                notificationTargetRetrieveService,
                notificationEventOperationService,
                notificationDeliveryStrategyFactory
        );
    }

    @Test
    void should_initialize_event_deliver_to_every_target_and_mark_event_as_sent() throws Exception {
        NotificationSendVo sendVo = buildSendVo(Boolean.FALSE);
        NotificationEvent notificationEvent = new NotificationEvent();
        NotificationTargetDto firstTarget = buildTarget("token-1");
        NotificationTargetDto secondTarget = buildTarget("token-2");
        when(notificationEventOperationService.initialize(sendVo)).thenReturn(notificationEvent);
        when(notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID)).thenReturn(List.of(firstTarget, secondTarget));
        when(notificationDeliveryStrategyFactory.getStrategy(NotificationProviderType.FIREBASE)).thenReturn(firebaseStrategy);

        notificationCreateService.create(sendVo);

        ArgumentCaptor<NotificationMessageVo> captor = ArgumentCaptor.forClass(NotificationMessageVo.class);
        InOrder inOrder = inOrder(notificationEventOperationService, firebaseStrategy);
        inOrder.verify(notificationEventOperationService).initialize(sendVo);
        inOrder.verify(firebaseStrategy, times(2)).send(captor.capture());
        inOrder.verify(notificationEventOperationService).updateEventState(notificationEvent, NotificationEventState.SENT);
        NotificationMessageVo message = captor.getAllValues().getFirst();
        assertThat(captor.getAllValues()).extracting(vo -> vo.getTarget().getExternalTargetId()).containsExactly("token-1", "token-2");
        assertThat(message.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(message.getTitle()).isEqualTo("Title");
        assertThat(message.getText()).isEqualTo("Text");
        assertThat(message.getLaunchUrl()).isEqualTo("https://app.example/task");
        assertThat(message.getIsSilent()).isFalse();
        assertThat(message.getData().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(message.getData().getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(message.getData().getTaskId()).isEqualTo(TASK_ID);
        assertThat(message.getData().getTaskTag()).isEqualTo("JIT-1");
        assertThat(message.getData().getNotificationType()).isEqualTo(NotificationType.TASK_INITIALIZED);
        assertThat(message.getData().getSenderSessionId()).isEqualTo(SENDER_SESSION_ID);
    }

    @Test
    void should_not_deliver_when_notification_is_silent_but_still_mark_event_as_sent() {
        NotificationSendVo sendVo = buildSendVo(Boolean.TRUE);
        NotificationEvent notificationEvent = new NotificationEvent();
        when(notificationEventOperationService.initialize(sendVo)).thenReturn(notificationEvent);
        when(notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID)).thenReturn(List.of(buildTarget("token-1")));

        notificationCreateService.create(sendVo);

        verifyNoInteractions(notificationDeliveryStrategyFactory);
        verify(notificationEventOperationService).updateEventState(notificationEvent, NotificationEventState.SENT);
    }

    @Test
    void should_not_deliver_when_silent_flag_is_missing() {
        NotificationSendVo sendVo = buildSendVo(null);
        NotificationEvent notificationEvent = new NotificationEvent();
        when(notificationEventOperationService.initialize(sendVo)).thenReturn(notificationEvent);
        when(notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID)).thenReturn(List.of(buildTarget("token-1")));

        notificationCreateService.create(sendVo);

        verifyNoInteractions(notificationDeliveryStrategyFactory);
    }

    @Test
    void should_mark_event_as_sent_when_account_has_no_targets() {
        NotificationSendVo sendVo = buildSendVo(Boolean.FALSE);
        NotificationEvent notificationEvent = new NotificationEvent();
        when(notificationEventOperationService.initialize(sendVo)).thenReturn(notificationEvent);
        when(notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID)).thenReturn(List.of());

        notificationCreateService.create(sendVo);

        verifyNoInteractions(notificationDeliveryStrategyFactory);
        verify(notificationEventOperationService).updateEventState(notificationEvent, NotificationEventState.SENT);
    }

    @Test
    void should_keep_delivering_to_other_targets_when_one_delivery_fails() throws Exception {
        NotificationSendVo sendVo = buildSendVo(Boolean.FALSE);
        NotificationEvent notificationEvent = new NotificationEvent();
        when(notificationEventOperationService.initialize(sendVo)).thenReturn(notificationEvent);
        when(notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID)).thenReturn(List.of(buildTarget("token-1"), buildTarget("token-2")));
        when(notificationDeliveryStrategyFactory.getStrategy(NotificationProviderType.FIREBASE)).thenReturn(firebaseStrategy);
        doThrow(new IllegalStateException("delivery failed")).doNothing().when(firebaseStrategy).send(any(NotificationMessageVo.class));

        notificationCreateService.create(sendVo);

        verify(firebaseStrategy, times(2)).send(any(NotificationMessageVo.class));
        verify(notificationEventOperationService).updateEventState(notificationEvent, NotificationEventState.SENT);
    }

    @Test
    void should_mark_event_as_sent_when_provider_has_no_strategy() throws Exception {
        NotificationSendVo sendVo = buildSendVo(Boolean.FALSE);
        NotificationEvent notificationEvent = new NotificationEvent();
        when(notificationEventOperationService.initialize(sendVo)).thenReturn(notificationEvent);
        when(notificationTargetRetrieveService.retrieveLatestAccountTargets(ACCOUNT_ID)).thenReturn(List.of(buildTarget("token-1")));
        when(notificationDeliveryStrategyFactory.getStrategy(NotificationProviderType.FIREBASE)).thenThrow(new NotSupportedAuthStrategyException());

        notificationCreateService.create(sendVo);

        verify(firebaseStrategy, never()).send(any(NotificationMessageVo.class));
        verify(notificationEventOperationService).updateEventState(notificationEvent, NotificationEventState.SENT);
    }

    private NotificationSendVo buildSendVo(Boolean isSilent) {
        NotificationSendVo sendVo = new NotificationSendVo();
        sendVo.setAccountId(ACCOUNT_ID);
        sendVo.setWorkspaceId(WORKSPACE_ID);
        sendVo.setProjectId(PROJECT_ID);
        sendVo.setTaskId(TASK_ID);
        sendVo.setTaskTag("JIT-1");
        sendVo.setTitle("Title");
        sendVo.setText("Text");
        sendVo.setLaunchUrl("https://app.example/task");
        sendVo.setIsSilent(isSilent);
        sendVo.setNotificationType(NotificationType.TASK_INITIALIZED);
        sendVo.setSenderSessionId(SENDER_SESSION_ID);
        return sendVo;
    }

    private NotificationTargetDto buildTarget(String externalTargetId) {
        NotificationTargetDto target = new NotificationTargetDto();
        target.setExternalTargetId(externalTargetId);
        target.setAccountId(ACCOUNT_ID);
        target.setProviderType(NotificationProviderType.FIREBASE);
        return target;
    }
}

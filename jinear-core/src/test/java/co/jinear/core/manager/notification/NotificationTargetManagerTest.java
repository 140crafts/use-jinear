package co.jinear.core.manager.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notification.NotificationTargetInitializeRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.request.notification.NotificationTargetInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.notification.NotificationTargetInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.notification.NotificationTargetOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationTargetManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private NotificationTargetOperationService notificationTargetOperationService;
    @Mock
    private NotificationTargetInitializeRequestConverter notificationTargetInitializeRequestConverter;

    private NotificationTargetManager notificationTargetManager;

    @BeforeEach
    void setUp() {
        notificationTargetManager = new NotificationTargetManager(
                sessionInfoService,
                notificationTargetOperationService,
                notificationTargetInitializeRequestConverter
        );
    }

    @Test
    void should_initialize_target_with_current_account_and_session() {
        NotificationTargetInitializeRequest request = new NotificationTargetInitializeRequest();
        request.setExternalTargetId("token-1");
        request.setProviderType(NotificationProviderType.FIREBASE);
        NotificationTargetInitializeVo vo = new NotificationTargetInitializeVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notificationTargetInitializeRequestConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(vo);

        BaseResponse response = notificationTargetManager.initializeNotificationTarget(request);

        assertThat(response).isNotNull();
        InOrder inOrder = inOrder(sessionInfoService, notificationTargetInitializeRequestConverter, notificationTargetOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(notificationTargetInitializeRequestConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(notificationTargetOperationService).initializeNotificationTarget(vo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_initialize_target_when_session_has_no_account() {
        NotificationTargetInitializeRequest request = new NotificationTargetInitializeRequest();
        when(sessionInfoService.currentAccountId()).thenThrow(new BusinessException());

        assertThatThrownBy(() -> notificationTargetManager.initializeNotificationTarget(request))
                .isInstanceOf(BusinessException.class);

        verify(notificationTargetOperationService, never()).initializeNotificationTarget(any());
    }
}

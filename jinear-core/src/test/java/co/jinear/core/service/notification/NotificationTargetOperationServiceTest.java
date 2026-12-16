package co.jinear.core.service.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notification.InitializeNotificationTargetVoConverter;
import co.jinear.core.converter.notification.NotificationTargetDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.entity.notification.NotificationTarget;
import co.jinear.core.model.vo.notification.NotificationTargetInitializeVo;
import co.jinear.core.repository.NotificationTargetRepository;
import co.jinear.core.service.account.AccountCommunicationPermissionService;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotificationTargetOperationServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String EXTERNAL_TARGET_ID = "token-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private NotificationTargetRepository notificationTargetRepository;
    @Mock
    private InitializeNotificationTargetVoConverter initializeNotificationTargetVoConverter;
    @Mock
    private NotificationTargetDtoConverter notificationTargetDtoConverter;
    @Mock
    private NotificationTargetRetrieveService notificationTargetRetrieveService;
    @Mock
    private AccountCommunicationPermissionService accountCommunicationPermissionService;
    @Mock
    private PassiveService passiveService;

    private NotificationTargetOperationService notificationTargetOperationService;

    @BeforeEach
    void setUp() {
        notificationTargetOperationService = new NotificationTargetOperationService(
                notificationTargetRepository,
                initializeNotificationTargetVoConverter,
                notificationTargetDtoConverter,
                notificationTargetRetrieveService,
                accountCommunicationPermissionService,
                passiveService
        );
    }

    @Test
    void should_save_new_target_and_allow_push_notifications_of_the_account() {
        NotificationTargetInitializeVo vo = buildInitializeVo();
        NotificationTarget notificationTarget = new NotificationTarget();
        notificationTarget.setAccountId(ACCOUNT_ID);
        NotificationTargetDto targetDto = new NotificationTargetDto();
        when(notificationTargetRetrieveService.retrieveEntityBySessionIdAndExternalTargetId(SESSION_ID, EXTERNAL_TARGET_ID)).thenReturn(Optional.empty());
        when(initializeNotificationTargetVoConverter.convert(vo)).thenReturn(notificationTarget);
        when(notificationTargetRepository.save(notificationTarget)).thenReturn(notificationTarget);
        when(notificationTargetDtoConverter.convert(notificationTarget)).thenReturn(targetDto);

        NotificationTargetDto result = notificationTargetOperationService.initializeNotificationTarget(vo);

        assertThat(result).isSameAs(targetDto);
        InOrder inOrder = inOrder(notificationTargetRepository, accountCommunicationPermissionService);
        inOrder.verify(notificationTargetRepository).save(notificationTarget);
        inOrder.verify(accountCommunicationPermissionService).updatePushNotification(ACCOUNT_ID, Boolean.TRUE);
    }

    @Test
    void should_return_existing_target_without_saving_a_second_one() {
        NotificationTargetInitializeVo vo = buildInitializeVo();
        NotificationTarget existing = new NotificationTarget();
        NotificationTargetDto targetDto = new NotificationTargetDto();
        when(notificationTargetRetrieveService.retrieveEntityBySessionIdAndExternalTargetId(SESSION_ID, EXTERNAL_TARGET_ID)).thenReturn(Optional.of(existing));
        when(notificationTargetDtoConverter.convert(existing)).thenReturn(targetDto);

        NotificationTargetDto result = notificationTargetOperationService.initializeNotificationTarget(vo);

        assertThat(result).isSameAs(targetDto);
        verify(notificationTargetRepository, never()).save(any(NotificationTarget.class));
        verifyNoInteractions(initializeNotificationTargetVoConverter, accountCommunicationPermissionService);
    }

    @Test
    void should_set_passive_id_on_the_target_of_the_session_and_return_it() {
        NotificationTarget notificationTarget = new NotificationTarget();
        when(notificationTargetRetrieveService.retrieveEntityBySessionId(SESSION_ID)).thenReturn(Optional.of(notificationTarget));
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String result = notificationTargetOperationService.removeNotificationTarget(SESSION_ID);

        assertThat(result).isEqualTo(PASSIVE_ID);
        assertThat(notificationTarget.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(notificationTargetRepository).save(notificationTarget);
    }

    @Test
    void should_throw_exception_when_session_has_no_target_to_remove() {
        when(notificationTargetRetrieveService.retrieveEntityBySessionId(SESSION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationTargetOperationService.removeNotificationTarget(SESSION_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService);
        verify(notificationTargetRepository, never()).save(any(NotificationTarget.class));
    }

    @Test
    void should_make_every_target_of_the_account_passive() {
        notificationTargetOperationService.updateAllAsPassiveWithAccountId(ACCOUNT_ID, PASSIVE_ID);

        verify(notificationTargetRepository).updateAllByAccountId(ACCOUNT_ID, PASSIVE_ID);
    }

    private NotificationTargetInitializeVo buildInitializeVo() {
        NotificationTargetInitializeVo vo = new NotificationTargetInitializeVo();
        vo.setAccountId(ACCOUNT_ID);
        vo.setSessionInfoId(SESSION_ID);
        vo.setExternalTargetId(EXTERNAL_TARGET_ID);
        return vo;
    }
}

package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.repository.AccountRepository;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.notification.NotificationTargetOperationService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.service.reminder.ReminderOperationService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class AccountUpdateServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String MEDIA_ID = "media-1";
    private static final String TIME_ZONE = "GMT+03:00";

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private NotificationTargetOperationService notificationTargetOperationService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private ReminderOperationService reminderOperationService;

    private AccountUpdateService accountUpdateService;

    @BeforeEach
    void setUp() {
        accountUpdateService = new AccountUpdateService(
                accountRepository,
                mediaOperationService,
                mediaRetrieveService,
                notificationTargetOperationService,
                passiveService,
                workspaceMemberService,
                projectMemberService,
                reminderOperationService
        );
    }

    @Test
    void should_update_email_confirmed() {
        accountUpdateService.updateEmailConfirmed(ACCOUNT_ID, true);

        verify(accountRepository).updateEmailConfirmed(ACCOUNT_ID, true);
        verifyNoMoreInteractions(accountRepository);
    }

    @Test
    void should_update_email_and_email_confirmed() {
        accountUpdateService.updateEmailAndEmailConfirmed(ACCOUNT_ID, "new@jinear.test", false);

        verify(accountRepository).updateEmailAndEmailConfirmed(ACCOUNT_ID, "new@jinear.test", false);
        verifyNoMoreInteractions(accountRepository);
    }

    @Test
    void should_update_locale() {
        accountUpdateService.updateAccountLocale(ACCOUNT_ID, LocaleType.TR);

        verify(accountRepository).updateLocaleType(ACCOUNT_ID, LocaleType.TR);
        verifyNoMoreInteractions(accountRepository);
    }

    @Test
    void should_update_time_zone() {
        accountUpdateService.updateAccountTimeZone(ACCOUNT_ID, TIME_ZONE);

        verify(accountRepository).updateTimeZone(ACCOUNT_ID, TIME_ZONE);
        verifyNoMoreInteractions(accountRepository);
    }

    @Test
    void should_anonymize_account_and_passivate_everything_it_owns_with_one_passive() {
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        profilePicture.setMediaId(MEDIA_ID);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.of(profilePicture));

        accountUpdateService.anonymizeAccount(ACCOUNT_ID);

        ArgumentCaptor<RemoveMediaVo> removeMediaCaptor = ArgumentCaptor.forClass(RemoveMediaVo.class);
        InOrder inOrder = Mockito.inOrder(passiveService, accountRepository, mediaRetrieveService, mediaOperationService, notificationTargetOperationService, workspaceMemberService, projectMemberService, reminderOperationService);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(accountRepository).updateGhostAndEmailAsEmpty(ACCOUNT_ID);
        inOrder.verify(mediaRetrieveService).retrieveProfilePictureOptional(ACCOUNT_ID);
        inOrder.verify(mediaOperationService).deleteMedia(removeMediaCaptor.capture());
        inOrder.verify(notificationTargetOperationService).updateAllAsPassiveWithAccountId(ACCOUNT_ID, PASSIVE_ID);
        inOrder.verify(workspaceMemberService).removeAllMembershipsOfAnAccount(ACCOUNT_ID, PASSIVE_ID);
        inOrder.verify(projectMemberService).removeAllProjectMembershipsOfAnAccount(ACCOUNT_ID, PASSIVE_ID);
        inOrder.verify(reminderOperationService).passivizeReminderAndAllActiveJobsRelatedWithOwner(ACCOUNT_ID, PASSIVE_ID);
        inOrder.verifyNoMoreInteractions();
        RemoveMediaVo removeMediaVo = removeMediaCaptor.getValue();
        assertThat(removeMediaVo.getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(removeMediaVo.getMediaId()).isEqualTo(MEDIA_ID);
    }

    @Test
    void should_anonymize_account_without_media_delete_when_it_has_no_profile_picture() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.empty());

        accountUpdateService.anonymizeAccount(ACCOUNT_ID);

        verifyNoInteractions(mediaOperationService);
        verify(accountRepository).updateGhostAndEmailAsEmpty(ACCOUNT_ID);
        verify(workspaceMemberService).removeAllMembershipsOfAnAccount(ACCOUNT_ID, PASSIVE_ID);
    }
}

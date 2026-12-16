package co.jinear.core.manager.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.AccountsWorkspacePerspectiveDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.workspace.AccountsWorkspacePerspectiveDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.account.ConfirmEmailRequest;
import co.jinear.core.model.request.account.ResendConfirmEmailRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountRetrieveResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountMailConfirmationService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-info-1";
    private static final String FIRST_WORKSPACE_ID = "workspace-1";
    private static final String SECOND_WORKSPACE_ID = "workspace-2";
    private static final String EMAIL = "user@jinear.test";
    private static final String PASSWORD = "password-1";
    private static final String CODE = "123456";

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountMailConfirmationService accountMailConfirmationService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AccountsWorkspacePerspectiveDtoConverter accountsWorkspacePerspectiveDtoConverter;
    @Mock
    private MediaRetrieveService mediaRetrieveService;

    private AccountManager accountManager;

    @BeforeEach
    void setUp() {
        accountManager = new AccountManager(
                accountRetrieveService,
                accountMailConfirmationService,
                workspaceRetrieveService,
                sessionInfoService,
                accountsWorkspacePerspectiveDtoConverter,
                mediaRetrieveService
        );
    }

    @Test
    void should_retrieve_current_account_with_workspaces_profile_pictures_and_session() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        DetailedWorkspaceMemberDto firstMembership = new DetailedWorkspaceMemberDto();
        DetailedWorkspaceMemberDto secondMembership = new DetailedWorkspaceMemberDto();
        AccountsWorkspacePerspectiveDto firstWorkspace = buildWorkspacePerspective(FIRST_WORKSPACE_ID);
        AccountsWorkspacePerspectiveDto secondWorkspace = buildWorkspacePerspective(SECOND_WORKSPACE_ID);
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_INFO_ID);
        when(accountRetrieveService.retrieveWithBasicInfo(ACCOUNT_ID)).thenReturn(accountDto);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of(firstMembership, secondMembership));
        when(accountsWorkspacePerspectiveDtoConverter.convert(firstMembership)).thenReturn(firstWorkspace);
        when(accountsWorkspacePerspectiveDtoConverter.convert(secondMembership)).thenReturn(secondWorkspace);
        when(mediaRetrieveService.retrieveProfilePictureOptional(FIRST_WORKSPACE_ID)).thenReturn(Optional.of(profilePicture));
        when(mediaRetrieveService.retrieveProfilePictureOptional(SECOND_WORKSPACE_ID)).thenReturn(Optional.empty());

        AccountRetrieveResponse response = accountManager.retrieveCurrentAccount();

        assertThat(response.getSessionId()).isEqualTo(SESSION_INFO_ID);
        assertThat(response.getAccountDto()).isSameAs(accountDto);
        assertThat(accountDto.getWorkspaces()).containsExactly(firstWorkspace, secondWorkspace);
        assertThat(firstWorkspace.getProfilePicture()).isSameAs(profilePicture);
        assertThat(secondWorkspace.getProfilePicture()).isNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, accountRetrieveService, workspaceRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(accountRetrieveService).retrieveWithBasicInfo(ACCOUNT_ID);
        inOrder.verify(workspaceRetrieveService).retrieveAccountWorkspaces(ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_current_account_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_INFO_ID);
        when(accountRetrieveService.retrieveWithBasicInfo(ACCOUNT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> accountManager.retrieveCurrentAccount())
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceRetrieveService, mediaRetrieveService);
    }

    @Test
    void should_retrieve_account_by_id_without_session() {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        when(accountRetrieveService.retrieveWithBasicInfo(ACCOUNT_ID)).thenReturn(accountDto);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(List.of());

        AccountRetrieveResponse response = accountManager.retrieveAccount(ACCOUNT_ID);

        assertThat(response.getAccountDto()).isSameAs(accountDto);
        assertThat(response.getSessionId()).isNull();
        assertThat(accountDto.getWorkspaces()).isEmpty();
        verifyNoInteractions(sessionInfoService);
    }

    @Test
    void should_confirm_email_with_email_password_and_code() {
        ConfirmEmailRequest request = new ConfirmEmailRequest();
        request.setEmail(EMAIL);
        request.setPassword(PASSWORD);
        request.setCode(CODE);

        BaseResponse response = accountManager.confirmEmail(request);

        assertThat(response).isNotNull();
        verify(accountMailConfirmationService).confirmEmail(EMAIL, PASSWORD, CODE);
    }

    @Test
    void should_throw_exception_when_email_confirmation_fails() {
        ConfirmEmailRequest request = new ConfirmEmailRequest();
        request.setEmail(EMAIL);
        request.setPassword(PASSWORD);
        request.setCode(CODE);
        doThrow(new BusinessException("account.confirm-email-code-invalid")).when(accountMailConfirmationService).confirmEmail(EMAIL, PASSWORD, CODE);

        assertThatThrownBy(() -> accountManager.confirmEmail(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.confirm-email-code-invalid");
    }

    @Test
    void should_resend_confirm_email_mail_with_requested_locale() {
        ResendConfirmEmailRequest request = new ResendConfirmEmailRequest();
        request.setEmail(EMAIL);
        request.setLocale(LocaleType.TR);

        BaseResponse response = accountManager.resendConfirmEmail(request);

        assertThat(response).isNotNull();
        verify(accountMailConfirmationService).resendConfirmEmailMail(EMAIL, LocaleType.TR);
    }

    private AccountsWorkspacePerspectiveDto buildWorkspacePerspective(String workspaceId) {
        AccountsWorkspacePerspectiveDto accountsWorkspacePerspectiveDto = new AccountsWorkspacePerspectiveDto();
        accountsWorkspacePerspectiveDto.setWorkspaceId(workspaceId);
        return accountsWorkspacePerspectiveDto;
    }
}

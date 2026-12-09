package co.jinear.core.manager.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.oauth.RetrieveMobileLoginRedirectInfoRequest;
import co.jinear.core.model.response.auth.AuthRedirectInfoResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.google.GoogleRedirectInfoService;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GoogleOAuthRedirectInfoManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String FLAG_OFF = "management.instance-flag.disabled";

    @Mock
    private GoogleRedirectInfoService googleRedirectInfoService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private InstanceFlagService instanceFlagService;

    private GoogleOAuthRedirectInfoManager googleOAuthRedirectInfoManager;

    @BeforeEach
    void setUp() {
        googleOAuthRedirectInfoManager = new GoogleOAuthRedirectInfoManager(
                googleRedirectInfoService,
                sessionInfoService,
                workspaceValidator,
                instanceFlagService
        );
    }

    @Test
    void should_retrieve_the_login_url() {
        when(googleRedirectInfoService.retrieveLoginUrl()).thenReturn("https://accounts.google.test/login");

        AuthRedirectInfoResponse response = googleOAuthRedirectInfoManager.retrieveLoginRedirectUrl();

        assertThat(response.getRedirectUrl()).isEqualTo("https://accounts.google.test/login");
    }

    @Test
    void should_refuse_the_login_url_when_google_login_is_off() {
        doThrow(new BusinessException(FLAG_OFF)).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_GOOGLE, Boolean.TRUE);

        assertThatThrownBy(() -> googleOAuthRedirectInfoManager.retrieveLoginRedirectUrl())
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(googleRedirectInfoService);
    }

    @Test
    void should_retrieve_the_mobile_login_url_with_the_csrf_value() {
        RetrieveMobileLoginRedirectInfoRequest request = new RetrieveMobileLoginRedirectInfoRequest();
        request.setCsrf("csrf-1");
        when(googleRedirectInfoService.retrieveMobileLoginUrl("csrf-1")).thenReturn("https://accounts.google.test/mobile");

        AuthRedirectInfoResponse response = googleOAuthRedirectInfoManager.retrieveMobileLoginRedirectUrl(request);

        assertThat(response.getRedirectUrl()).isEqualTo("https://accounts.google.test/mobile");
    }

    @Test
    void should_refuse_the_mobile_login_url_when_google_login_is_off() {
        RetrieveMobileLoginRedirectInfoRequest request = new RetrieveMobileLoginRedirectInfoRequest();
        request.setCsrf("csrf-1");
        doThrow(new BusinessException(FLAG_OFF)).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_GOOGLE, Boolean.TRUE);

        assertThatThrownBy(() -> googleOAuthRedirectInfoManager.retrieveMobileLoginRedirectUrl(request))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(googleRedirectInfoService);
    }

    @Test
    void should_retrieve_the_attach_mail_url_for_a_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(googleRedirectInfoService.retrieveAttachMailUrl(WORKSPACE_ID)).thenReturn("https://accounts.google.test/mail");

        AuthRedirectInfoResponse response = googleOAuthRedirectInfoManager.retrieveAttachMailUrl(WORKSPACE_ID);

        assertThat(response.getRedirectUrl()).isEqualTo("https://accounts.google.test/mail");
    }

    @Test
    void should_refuse_the_attach_mail_url_for_a_non_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> googleOAuthRedirectInfoManager.retrieveAttachMailUrl(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleRedirectInfoService);
    }

    @Test
    void should_retrieve_the_attach_calendar_url_for_a_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(googleRedirectInfoService.retrieveAttachCalendarUrl(WORKSPACE_ID)).thenReturn("https://accounts.google.test/calendar");

        AuthRedirectInfoResponse response = googleOAuthRedirectInfoManager.retrieveAttachCalendarUrl(WORKSPACE_ID);

        assertThat(response.getRedirectUrl()).isEqualTo("https://accounts.google.test/calendar");
    }

    @Test
    void should_refuse_the_attach_calendar_url_when_the_flag_is_off() {
        doThrow(new BusinessException(FLAG_OFF)).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.ATTACH_GOOGLE_CALENDAR, Boolean.TRUE);

        assertThatThrownBy(() -> googleOAuthRedirectInfoManager.retrieveAttachCalendarUrl(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(sessionInfoService);
        verifyNoInteractions(googleRedirectInfoService);
    }

    @Test
    void should_refuse_the_attach_calendar_url_for_a_non_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> googleOAuthRedirectInfoManager.retrieveAttachCalendarUrl(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleRedirectInfoService);
    }
}

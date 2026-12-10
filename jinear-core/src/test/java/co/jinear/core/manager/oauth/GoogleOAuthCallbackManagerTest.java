package co.jinear.core.manager.oauth;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GoogleScopeConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.model.dto.google.GoogleHandleTokenDto;
import co.jinear.core.model.dto.google.GoogleUserInfoDto;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.google.GoogleScopeType;
import co.jinear.core.model.enumtype.google.UserConsentPurposeType;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.response.auth.AuthResponse;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.model.vo.calendar.InitializeCalendarVo;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.auth.AuthenticationStrategy;
import co.jinear.core.service.auth.AuthenticationStrategyFactory;
import co.jinear.core.service.calendar.CalendarOperationService;
import co.jinear.core.service.calendar.CalendarRetrieveService;
import co.jinear.core.service.feed.FeedOperationService;
import co.jinear.core.service.feed.FeedRetrieveService;
import co.jinear.core.service.google.GoogleCallbackHandlerService;
import co.jinear.core.service.integration.IntegrationHandleService;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.token.TokenService;
import co.jinear.core.system.JwtHelper;
import co.jinear.core.validator.oauth.GoogleOAuthStateValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GoogleOAuthCallbackManagerTest extends BaseTest {

    private static final String CODE = "google-code";
    private static final String SCOPES = "email profile";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String EMAIL = "member@jinear.test";
    private static final String USER_INFO_ID = "google-user-1";
    private static final String INTEGRATION_INFO_ID = "integration-1";
    private static final String HOME_URL = "https://app.jinear.test/";
    private static final String MOBILE_REDIRECT = "https://app.jinear.test/mobile-redirect?x=1";
    private static final String STATE_TOKEN = "state-token-1";
    private static final String OTHER_STATE_TOKEN = "state-token-2";
    private static final String LOGIN_STATE = "{\"stateToken\":\"state-token-1\"}";
    private static final String ATTACH_STATE = "{\"workspaceId\":\"workspace-1\",\"stateToken\":\"state-token-1\"}";

    @Mock
    private AuthenticationStrategyFactory authenticationStrategyFactory;
    @Mock
    private AuthenticationStrategy authenticationStrategy;
    @Mock
    private PassiveService passiveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AuthCookieManager authCookieManager;
    @Mock
    private JwtHelper jwtHelper;
    @Mock
    private GoogleCallbackHandlerService googleCallbackHandlerService;
    @Mock
    private IntegrationHandleService integrationHandleService;
    @Mock
    private GoogleScopeConverter googleScopeConverter;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private FeedOperationService feedOperationService;
    @Mock
    private FeedRetrieveService feedRetrieveService;
    @Mock
    private CalendarRetrieveService calendarRetrieveService;
    @Mock
    private CalendarOperationService calendarOperationService;
    @Mock
    private TokenService tokenService;
    @Mock
    private InstanceFlagService instanceFlagService;
    @Mock
    private GoogleOAuthStateValidator googleOAuthStateValidator;

    private GoogleOAuthCallbackManager googleOAuthCallbackManager;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setHomeUrl(HOME_URL);
        feProperties.setMobileLoginRedirect(MOBILE_REDIRECT);
        googleOAuthCallbackManager = new GoogleOAuthCallbackManager(
                authenticationStrategyFactory,
                passiveService,
                sessionInfoService,
                authCookieManager,
                jwtHelper,
                googleCallbackHandlerService,
                integrationHandleService,
                googleScopeConverter,
                new Gson(),
                workspaceValidator,
                feedOperationService,
                feedRetrieveService,
                calendarRetrieveService,
                calendarOperationService,
                feProperties,
                tokenService,
                instanceFlagService,
                googleOAuthStateValidator
        );
    }

    @Test
    void should_refuse_login_when_google_login_is_off() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        doThrow(new BusinessException("management.instance-flag.disabled")).when(instanceFlagService)
                .validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_GOOGLE, Boolean.TRUE);

        assertThatThrownBy(() -> googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, STATE_TOKEN, response))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(googleCallbackHandlerService);
        verifyNoInteractions(authenticationStrategyFactory);
    }

    @Test
    void should_login_set_the_cookie_and_redirect_home_for_a_web_login() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubLogin(null);
        when(sessionInfoService.initialize(ProviderType.OAUTH_MAIL, ACCOUNT_ID)).thenReturn("session-1");
        when(jwtHelper.generateToken(any(AuthResponseVo.class), any(String.class))).thenReturn("jwt-1");

        AuthResponse authResponse = googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, STATE_TOKEN, response);

        assertThat(authResponse.getToken()).isEqualTo("jwt-1");
        assertThat(response.getRedirectedUrl()).isEqualTo(HOME_URL);
        verify(authCookieManager).addAuthCookie("jwt-1", response);
        verify(integrationHandleService).initializeOrUpdateInfo(ACCOUNT_ID, IntegrationProvider.GOOGLE, IntegrationScopeType.LOGIN, USER_INFO_ID);
        verifyNoInteractions(tokenService);
    }

    @Test
    void should_check_the_state_token_and_clear_the_state_cookie_before_the_token_exchange_on_login() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubLogin(null);
        when(sessionInfoService.initialize(ProviderType.OAUTH_MAIL, ACCOUNT_ID)).thenReturn("session-1");
        when(jwtHelper.generateToken(any(AuthResponseVo.class), any(String.class))).thenReturn("jwt-1");

        googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, STATE_TOKEN, response);

        InOrder inOrder = inOrder(googleOAuthStateValidator, authCookieManager, googleCallbackHandlerService);
        inOrder.verify(googleOAuthStateValidator).validateStateTokenMatchesCookie(STATE_TOKEN, STATE_TOKEN);
        inOrder.verify(authCookieManager).invalidateGoogleOAuthStateCookie(response);
        inOrder.verify(googleCallbackHandlerService).handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN);
    }

    @Test
    void should_refuse_login_before_the_token_exchange_when_the_state_token_does_not_match_the_cookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        doThrow(new NoAccessException()).when(googleOAuthStateValidator).validateStateTokenMatchesCookie(STATE_TOKEN, OTHER_STATE_TOKEN);

        assertThatThrownBy(() -> googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, OTHER_STATE_TOKEN, response))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleCallbackHandlerService);
        verifyNoInteractions(authenticationStrategyFactory);
        verifyNoInteractions(authCookieManager);
    }

    @Test
    void should_refuse_login_without_a_state() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        doThrow(new NoAccessException()).when(googleOAuthStateValidator).validateStateTokenMatchesCookie(null, STATE_TOKEN);

        assertThatThrownBy(() -> googleOAuthCallbackManager.login(CODE, SCOPES, null, STATE_TOKEN, response))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleCallbackHandlerService);
        verifyNoInteractions(authCookieManager);
    }

    @Test
    void should_login_to_the_web_when_the_state_is_not_an_app_login() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubLogin(null);
        when(sessionInfoService.initialize(ProviderType.OAUTH_MAIL, ACCOUNT_ID)).thenReturn("session-1");
        when(jwtHelper.generateToken(any(AuthResponseVo.class), any(String.class))).thenReturn("jwt-1");

        googleOAuthCallbackManager.login(CODE, SCOPES, "{\"appLogin\":false,\"csrf\":\"c\",\"stateToken\":\"state-token-1\"}", STATE_TOKEN, response);

        assertThat(response.getRedirectedUrl()).isEqualTo(HOME_URL);
        verifyNoInteractions(tokenService);
    }

    @Test
    @Disabled("JIN-625")
    void should_hand_an_app_login_a_single_use_token_and_set_no_cookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubLogin(null);

        AuthResponse authResponse = googleOAuthCallbackManager.login(CODE, SCOPES, "{\"appLogin\":true,\"csrf\":\"csrf-1\",\"stateToken\":\"state-token-1\"}", STATE_TOKEN, response);

        assertThat(authResponse).isNull();
        ArgumentCaptor<GenerateTokenVo> captor = ArgumentCaptor.forClass(GenerateTokenVo.class);
        verify(tokenService).generateToken(captor.capture());
        GenerateTokenVo generated = captor.getValue();
        assertThat(generated.getTokenType()).isEqualTo(TokenType.SINGLE_USE_LOGIN_TOKEN);
        assertThat(generated.getRelatedObject()).isEqualTo(ACCOUNT_ID);
        assertThat(generated.getCommonToken()).isEqualTo("csrf-1");
        assertThat(generated.getTtl()).isEqualTo(300_000L);
        assertThat(response.getRedirectedUrl()).isEqualTo(MOBILE_REDIRECT + "&u=" + generated.getUniqueToken());
        verify(authCookieManager, never()).addAuthCookie(any(String.class), any());
        verify(sessionInfoService, never()).initialize(any(), any());
    }

    @Test
    void should_hand_the_ownership_of_a_replaced_scope_token_to_the_account_on_login() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubLogin("passive-1");
        when(sessionInfoService.initialize(ProviderType.OAUTH_MAIL, ACCOUNT_ID)).thenReturn("session-1");
        when(jwtHelper.generateToken(any(AuthResponseVo.class), any(String.class))).thenReturn("jwt-1");

        googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, STATE_TOKEN, response);

        verify(passiveService).assignOwnership("passive-1", ACCOUNT_ID);
    }

    @Test
    void should_authenticate_with_the_email_of_the_google_user() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubLogin(null);
        when(sessionInfoService.initialize(ProviderType.OAUTH_MAIL, ACCOUNT_ID)).thenReturn("session-1");
        when(jwtHelper.generateToken(any(AuthResponseVo.class), any(String.class))).thenReturn("jwt-1");

        googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, STATE_TOKEN, response);

        ArgumentCaptor<AuthVo> captor = ArgumentCaptor.forClass(AuthVo.class);
        verify(authenticationStrategy).auth(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo(EMAIL);
    }

    @Test
    void should_not_continue_login_when_the_token_exchange_fails() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN)).thenThrow(new BusinessException("google.error"));

        assertThatThrownBy(() -> googleOAuthCallbackManager.login(CODE, SCOPES, LOGIN_STATE, STATE_TOKEN, response))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(authenticationStrategyFactory);
        verify(authCookieManager, never()).addAuthCookie(any(String.class), any());
    }

    @Test
    void should_attach_a_calendar_and_create_it_when_the_workspace_has_none() {
        stubAttachCalendar("{\"workspaceId\":\"workspace-1\"}");
        when(calendarRetrieveService.checkCalendarExist(WORKSPACE_ID, ACCOUNT_ID, INTEGRATION_INFO_ID)).thenReturn(Boolean.FALSE);

        googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, STATE_TOKEN, new MockHttpServletResponse());

        ArgumentCaptor<InitializeCalendarVo> captor = ArgumentCaptor.forClass(InitializeCalendarVo.class);
        verify(calendarOperationService).initializeCalendar(captor.capture());
        assertThat(captor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().getInitializedBy()).isEqualTo(ACCOUNT_ID);
        assertThat(captor.getValue().getIntegrationInfoId()).isEqualTo(INTEGRATION_INFO_ID);
        assertThat(captor.getValue().getName()).isEqualTo(EMAIL);
        verify(integrationHandleService).initializeOrUpdateInfo(ACCOUNT_ID, IntegrationProvider.GOOGLE, IntegrationScopeType.CALENDAR, USER_INFO_ID);
    }

    @Test
    void should_attach_a_calendar_without_creating_a_second_one() {
        stubAttachCalendar("{\"workspaceId\":\"workspace-1\"}");
        when(calendarRetrieveService.checkCalendarExist(WORKSPACE_ID, ACCOUNT_ID, INTEGRATION_INFO_ID)).thenReturn(Boolean.TRUE);

        googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, STATE_TOKEN, new MockHttpServletResponse());

        verifyNoInteractions(calendarOperationService);
    }

    @Test
    void should_hand_the_ownership_of_a_replaced_scope_token_to_the_account_on_attach() {
        GoogleHandleTokenDto handled = stubAttachCalendar("{\"workspaceId\":\"workspace-1\"}");
        handled.setPassiveIdForScopeDeletion("passive-2");
        when(calendarRetrieveService.checkCalendarExist(WORKSPACE_ID, ACCOUNT_ID, INTEGRATION_INFO_ID)).thenReturn(Boolean.TRUE);

        googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, STATE_TOKEN, new MockHttpServletResponse());

        verify(passiveService).assignOwnership("passive-2", ACCOUNT_ID);
    }

    @Test
    void should_refuse_attaching_a_calendar_to_a_workspace_without_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, STATE_TOKEN, new MockHttpServletResponse()))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleCallbackHandlerService);
        verifyNoInteractions(integrationHandleService);
        verifyNoInteractions(calendarOperationService);
    }

    @Test
    void should_check_the_state_token_and_clear_the_state_cookie_before_the_token_exchange_on_attach() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        stubAttachCalendar(ATTACH_STATE);
        when(calendarRetrieveService.checkCalendarExist(WORKSPACE_ID, ACCOUNT_ID, INTEGRATION_INFO_ID)).thenReturn(Boolean.TRUE);

        googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, STATE_TOKEN, response);

        InOrder inOrder = inOrder(googleOAuthStateValidator, authCookieManager, googleCallbackHandlerService);
        inOrder.verify(googleOAuthStateValidator).validateStateTokenMatchesCookie(STATE_TOKEN, STATE_TOKEN);
        inOrder.verify(authCookieManager).invalidateGoogleOAuthStateCookie(response);
        inOrder.verify(googleCallbackHandlerService).handleToken(CODE, SCOPES, UserConsentPurposeType.ATTACH_CALENDAR);
    }

    @Test
    void should_refuse_attaching_a_calendar_when_the_state_token_does_not_match_the_cookie() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(googleOAuthStateValidator).validateStateTokenMatchesCookie(STATE_TOKEN, OTHER_STATE_TOKEN);

        assertThatThrownBy(() -> googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, OTHER_STATE_TOKEN, new MockHttpServletResponse()))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleCallbackHandlerService);
        verifyNoInteractions(integrationHandleService);
        verifyNoInteractions(calendarOperationService);
        verifyNoInteractions(authCookieManager);
    }

    @Test
    void should_refuse_attaching_a_mail_when_the_state_token_does_not_match_the_cookie() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(googleOAuthStateValidator).validateStateTokenMatchesCookie(STATE_TOKEN, OTHER_STATE_TOKEN);

        assertThatThrownBy(() -> googleOAuthCallbackManager.attachMail(CODE, SCOPES, ATTACH_STATE, OTHER_STATE_TOKEN, new MockHttpServletResponse()))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(googleCallbackHandlerService);
        verifyNoInteractions(integrationHandleService);
        verifyNoInteractions(feedOperationService);
        verifyNoInteractions(authCookieManager);
    }

    @Test
    void should_not_create_a_calendar_when_the_token_exchange_fails() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(googleScopeConverter.convert(SCOPES)).thenReturn(List.of(GoogleScopeType.values()));
        when(googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.ATTACH_CALENDAR)).thenThrow(new BusinessException("google.error"));

        assertThatThrownBy(() -> googleOAuthCallbackManager.attachCalendar(CODE, SCOPES, ATTACH_STATE, STATE_TOKEN, new MockHttpServletResponse()))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(integrationHandleService);
        verifyNoInteractions(calendarOperationService);
    }

    private GoogleHandleTokenDto stubLogin(String passiveId) {
        GoogleHandleTokenDto handled = buildHandled(passiveId);
        AuthResponseVo authResponseVo = new AuthResponseVo(ACCOUNT_ID, null, null);
        when(googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN)).thenReturn(handled);
        when(authenticationStrategyFactory.getStrategy(ProviderType.OAUTH_MAIL)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(any(AuthVo.class))).thenReturn(authResponseVo);
        return handled;
    }

    private GoogleHandleTokenDto stubAttachCalendar(String state) {
        GoogleHandleTokenDto handled = buildHandled(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(googleScopeConverter.convert(SCOPES)).thenReturn(List.of(GoogleScopeType.values()));
        when(googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.ATTACH_CALENDAR)).thenReturn(handled);
        when(integrationHandleService.initializeOrUpdateInfo(ACCOUNT_ID, IntegrationProvider.GOOGLE, IntegrationScopeType.CALENDAR, USER_INFO_ID)).thenReturn(INTEGRATION_INFO_ID);
        return handled;
    }

    private GoogleHandleTokenDto buildHandled(String passiveId) {
        GoogleUserInfoDto userInfo = new GoogleUserInfoDto();
        userInfo.setGoogleUserInfoId(USER_INFO_ID);
        userInfo.setEmail(EMAIL);
        return new GoogleHandleTokenDto(userInfo, passiveId);
    }
}

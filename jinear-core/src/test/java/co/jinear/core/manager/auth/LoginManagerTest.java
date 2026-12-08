package co.jinear.core.manager.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.auth.AuthVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.auth.AuthCompleteRequest;
import co.jinear.core.model.request.auth.AuthInitializeRequest;
import co.jinear.core.model.request.auth.LoginWithAppleRequest;
import co.jinear.core.model.request.auth.LoginWithPasswordRequest;
import co.jinear.core.model.request.auth.SingleUseTokenLoginRequest;
import co.jinear.core.model.response.auth.AuthInitializeResponse;
import co.jinear.core.model.response.auth.AuthResponse;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountLoginInitializeService;
import co.jinear.core.service.account.AccountUpdateService;
import co.jinear.core.service.auth.AuthenticationStrategy;
import co.jinear.core.service.auth.AuthenticationStrategyFactory;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.system.JwtHelper;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LoginManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String EMAIL = "user@jinear.test";
    private static final String PASSWORD = "password-1";
    private static final String SESSION_INFO_ID = "session-info-1";
    private static final String JWT_TOKEN = "jwt-token-1";
    private static final String TIME_ZONE = "GMT+03:00";
    private static final String CSRF = "csrf-1";
    private static final String CODE = "123456";

    @Mock
    private AccountLoginInitializeService accountLoginInitializeService;
    @Mock
    private AuthenticationStrategyFactory authenticationStrategyFactory;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private AuthCookieManager authCookieManager;
    @Mock
    private JwtHelper jwtHelper;
    @Mock
    private AuthVoConverter authVoConverter;
    @Mock
    private AccountUpdateService accountUpdateService;
    @Mock
    private InstanceFlagService instanceFlagService;
    @Mock
    private AuthenticationStrategy authenticationStrategy;
    @Mock
    private HttpServletResponse httpServletResponse;

    private LoginManager loginManager;

    @BeforeEach
    void setUp() {
        loginManager = new LoginManager(
                accountLoginInitializeService,
                authenticationStrategyFactory,
                sessionInfoService,
                authCookieManager,
                jwtHelper,
                authVoConverter,
                accountUpdateService,
                instanceFlagService
        );
    }

    @Test
    void should_initialize_email_otp_login_after_flag_is_validated() {
        AuthInitializeRequest request = new AuthInitializeRequest();
        request.setEmail(EMAIL);
        AuthVo authVo = new AuthVo();
        AuthVo initializedAuthVo = new AuthVo();
        AuthInitializeResponse authInitializeResponse = new AuthInitializeResponse();
        when(authVoConverter.map(request)).thenReturn(authVo);
        when(accountLoginInitializeService.emailLoginTokenRequest(authVo)).thenReturn(initializedAuthVo);
        when(authVoConverter.map(initializedAuthVo)).thenReturn(authInitializeResponse);

        AuthInitializeResponse response = loginManager.loginWithEmailOtpInitialize(request);

        assertThat(response).isSameAs(authInitializeResponse);
        InOrder inOrder = Mockito.inOrder(instanceFlagService, authVoConverter, accountLoginInitializeService);
        inOrder.verify(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_EMAIL_CODE, Boolean.TRUE);
        inOrder.verify(authVoConverter).map(request);
        inOrder.verify(accountLoginInitializeService).emailLoginTokenRequest(authVo);
        inOrder.verify(authVoConverter).map(initializedAuthVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_email_code_sign_in_is_disabled_on_otp_initialize() {
        AuthInitializeRequest request = new AuthInitializeRequest();
        doThrow(new BusinessException("common.error.system.validation-fail")).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_EMAIL_CODE, Boolean.TRUE);

        assertThatThrownBy(() -> loginManager.loginWithEmailOtpInitialize(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");

        verifyNoInteractions(authVoConverter, accountLoginInitializeService);
    }

    @Test
    void should_complete_email_otp_login_with_session_cookie_locale_and_time_zone() {
        AuthCompleteRequest request = new AuthCompleteRequest();
        request.setProvider(ProviderType.OTP_MAIL);
        request.setLocale(LocaleType.TR);
        request.setTimeZone(TIME_ZONE);
        AuthVo authVo = new AuthVo();
        AuthResponseVo authResponseVo = buildAuthResponseVo();
        when(authVoConverter.map(request)).thenReturn(authVo);
        when(authenticationStrategyFactory.getStrategy(ProviderType.OTP_MAIL)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(authVo)).thenReturn(authResponseVo);
        when(sessionInfoService.initialize(ProviderType.OTP_MAIL, ACCOUNT_ID)).thenReturn(SESSION_INFO_ID);
        when(jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID)).thenReturn(JWT_TOKEN);

        AuthResponse response = loginManager.emailOtpLoginComplete(request, httpServletResponse);

        assertThat(response.getToken()).isEqualTo(JWT_TOKEN);
        InOrder inOrder = Mockito.inOrder(authVoConverter, authenticationStrategyFactory, authenticationStrategy, sessionInfoService, jwtHelper, authCookieManager, accountUpdateService);
        inOrder.verify(authVoConverter).map(request);
        inOrder.verify(authenticationStrategyFactory).getStrategy(ProviderType.OTP_MAIL);
        inOrder.verify(authenticationStrategy).auth(authVo);
        inOrder.verify(sessionInfoService).initialize(ProviderType.OTP_MAIL, ACCOUNT_ID);
        inOrder.verify(jwtHelper).generateToken(authResponseVo, SESSION_INFO_ID);
        inOrder.verify(authCookieManager).addAuthCookie(JWT_TOKEN, httpServletResponse);
        inOrder.verify(accountUpdateService).updateAccountLocale(ACCOUNT_ID, LocaleType.TR);
        inOrder.verify(accountUpdateService).updateAccountTimeZone(ACCOUNT_ID, TIME_ZONE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_create_session_when_email_otp_authentication_fails() {
        AuthCompleteRequest request = new AuthCompleteRequest();
        request.setProvider(ProviderType.OTP_MAIL);
        AuthVo authVo = new AuthVo();
        when(authVoConverter.map(request)).thenReturn(authVo);
        when(authenticationStrategyFactory.getStrategy(ProviderType.OTP_MAIL)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(authVo)).thenThrow(new NoAccessException());

        assertThatThrownBy(() -> loginManager.emailOtpLoginComplete(request, httpServletResponse))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(sessionInfoService, jwtHelper, authCookieManager, accountUpdateService);
    }

    @Test
    void should_login_with_password_and_map_password_as_code() {
        LoginWithPasswordRequest request = new LoginWithPasswordRequest();
        request.setEmail(EMAIL);
        request.setPassword(PASSWORD);
        request.setLocale(LocaleType.TR);
        request.setTimeZone(TIME_ZONE);
        AuthResponseVo authResponseVo = buildAuthResponseVo();
        when(authenticationStrategyFactory.getStrategy(ProviderType.PASSWORD_MAIL)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(any(AuthVo.class))).thenReturn(authResponseVo);
        when(sessionInfoService.initialize(ProviderType.PASSWORD_MAIL, ACCOUNT_ID)).thenReturn(SESSION_INFO_ID);
        when(jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID)).thenReturn(JWT_TOKEN);

        AuthResponse response = loginManager.loginWithPassword(request, httpServletResponse);

        assertThat(response.getToken()).isEqualTo(JWT_TOKEN);
        ArgumentCaptor<AuthVo> authVoCaptor = ArgumentCaptor.forClass(AuthVo.class);
        verify(authenticationStrategy).auth(authVoCaptor.capture());
        AuthVo authVo = authVoCaptor.getValue();
        assertThat(authVo.getEmail()).isEqualTo(EMAIL);
        assertThat(authVo.getCode()).isEqualTo(PASSWORD);
        assertThat(authVo.getLocale()).isEqualTo(LocaleType.TR);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, jwtHelper, authCookieManager, accountUpdateService);
        inOrder.verify(sessionInfoService).initialize(ProviderType.PASSWORD_MAIL, ACCOUNT_ID);
        inOrder.verify(jwtHelper).generateToken(authResponseVo, SESSION_INFO_ID);
        inOrder.verify(authCookieManager).addAuthCookie(JWT_TOKEN, httpServletResponse);
        inOrder.verify(accountUpdateService).updateAccountLocale(ACCOUNT_ID, LocaleType.TR);
        inOrder.verify(accountUpdateService).updateAccountTimeZone(ACCOUNT_ID, TIME_ZONE);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(instanceFlagService);
    }

    @Test
    void should_not_update_locale_and_time_zone_when_they_are_not_given() {
        LoginWithPasswordRequest request = new LoginWithPasswordRequest();
        request.setEmail(EMAIL);
        request.setPassword(PASSWORD);
        request.setLocale(null);
        AuthResponseVo authResponseVo = buildAuthResponseVo();
        when(authenticationStrategyFactory.getStrategy(ProviderType.PASSWORD_MAIL)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(any(AuthVo.class))).thenReturn(authResponseVo);
        when(sessionInfoService.initialize(ProviderType.PASSWORD_MAIL, ACCOUNT_ID)).thenReturn(SESSION_INFO_ID);
        when(jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID)).thenReturn(JWT_TOKEN);

        AuthResponse response = loginManager.loginWithPassword(request, httpServletResponse);

        assertThat(response.getToken()).isEqualTo(JWT_TOKEN);
        verifyNoInteractions(accountUpdateService);
    }

    @Test
    void should_not_set_cookie_when_password_authentication_fails() {
        LoginWithPasswordRequest request = new LoginWithPasswordRequest();
        request.setEmail(EMAIL);
        request.setPassword(PASSWORD);
        when(authenticationStrategyFactory.getStrategy(ProviderType.PASSWORD_MAIL)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(any(AuthVo.class))).thenThrow(new BusinessException("common.error.bad-credentials"));

        assertThatThrownBy(() -> loginManager.loginWithPassword(request, httpServletResponse))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.bad-credentials");

        verifyNoInteractions(sessionInfoService, jwtHelper, authCookieManager, accountUpdateService);
    }

    @Test
    void should_login_with_apple_after_flag_is_validated() {
        LoginWithAppleRequest request = new LoginWithAppleRequest();
        request.setCode(CODE);
        request.setWebClient(Boolean.TRUE);
        request.setLocale(LocaleType.EN);
        AuthResponseVo authResponseVo = buildAuthResponseVo();
        when(authenticationStrategyFactory.getStrategy(ProviderType.SIGN_IN_WITH_APPLE)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(any(AuthVo.class))).thenReturn(authResponseVo);
        when(sessionInfoService.initialize(ProviderType.SIGN_IN_WITH_APPLE, ACCOUNT_ID)).thenReturn(SESSION_INFO_ID);
        when(jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID)).thenReturn(JWT_TOKEN);

        AuthResponse response = loginManager.loginWithApple(request, httpServletResponse);

        assertThat(response.getToken()).isEqualTo(JWT_TOKEN);
        ArgumentCaptor<AuthVo> authVoCaptor = ArgumentCaptor.forClass(AuthVo.class);
        InOrder inOrder = Mockito.inOrder(instanceFlagService, authenticationStrategy, authCookieManager, accountUpdateService);
        inOrder.verify(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_APPLE, Boolean.TRUE);
        inOrder.verify(authenticationStrategy).auth(authVoCaptor.capture());
        inOrder.verify(authCookieManager).addAuthCookie(JWT_TOKEN, httpServletResponse);
        inOrder.verify(accountUpdateService).updateAccountLocale(ACCOUNT_ID, LocaleType.EN);
        inOrder.verifyNoMoreInteractions();
        AuthVo authVo = authVoCaptor.getValue();
        assertThat(authVo.getCode()).isEqualTo(CODE);
        assertThat(authVo.getWebClient()).isTrue();
        assertThat(authVo.getLocale()).isEqualTo(LocaleType.EN);
    }

    @Test
    void should_throw_exception_when_apple_sign_in_is_disabled() {
        LoginWithAppleRequest request = new LoginWithAppleRequest();
        request.setCode(CODE);
        doThrow(new BusinessException("common.error.system.validation-fail")).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_APPLE, Boolean.TRUE);

        assertThatThrownBy(() -> loginManager.loginWithApple(request, httpServletResponse))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(authenticationStrategyFactory, sessionInfoService, jwtHelper, authCookieManager);
    }

    @Test
    void should_login_with_single_use_token_and_map_tokens() {
        SingleUseTokenLoginRequest request = new SingleUseTokenLoginRequest();
        request.setUniqueToken("unique-token-1");
        request.setCommonToken(CSRF);
        request.setTimeZone(TIME_ZONE);
        request.setLocale(null);
        AuthResponseVo authResponseVo = buildAuthResponseVo();
        when(authenticationStrategyFactory.getStrategy(ProviderType.SINGLE_USE_LOGIN_TOKEN)).thenReturn(authenticationStrategy);
        when(authenticationStrategy.auth(any(AuthVo.class))).thenReturn(authResponseVo);
        when(sessionInfoService.initialize(ProviderType.SINGLE_USE_LOGIN_TOKEN, ACCOUNT_ID)).thenReturn(SESSION_INFO_ID);
        when(jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID)).thenReturn(JWT_TOKEN);

        AuthResponse response = loginManager.loginWithSingleUseToken(request, httpServletResponse);

        assertThat(response.getToken()).isEqualTo(JWT_TOKEN);
        ArgumentCaptor<AuthVo> authVoCaptor = ArgumentCaptor.forClass(AuthVo.class);
        InOrder inOrder = Mockito.inOrder(instanceFlagService, authenticationStrategy, authCookieManager, accountUpdateService);
        inOrder.verify(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_EMAIL_CODE, Boolean.TRUE);
        inOrder.verify(authenticationStrategy).auth(authVoCaptor.capture());
        inOrder.verify(authCookieManager).addAuthCookie(JWT_TOKEN, httpServletResponse);
        inOrder.verify(accountUpdateService).updateAccountTimeZone(ACCOUNT_ID, TIME_ZONE);
        inOrder.verifyNoMoreInteractions();
        verify(accountUpdateService, never()).updateAccountLocale(any(), any());
        AuthVo authVo = authVoCaptor.getValue();
        assertThat(authVo.getCode()).isEqualTo("unique-token-1");
        assertThat(authVo.getCsrf()).isEqualTo(CSRF);
    }

    @Test
    void should_throw_exception_when_email_code_sign_in_is_disabled_on_single_use_token_login() {
        SingleUseTokenLoginRequest request = new SingleUseTokenLoginRequest();
        doThrow(new BusinessException("common.error.system.validation-fail")).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.SIGN_IN_WITH_EMAIL_CODE, Boolean.TRUE);

        assertThatThrownBy(() -> loginManager.loginWithSingleUseToken(request, httpServletResponse))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(authenticationStrategyFactory, sessionInfoService, jwtHelper, authCookieManager);
    }

    private AuthResponseVo buildAuthResponseVo() {
        List<GrantedAuthority> authorities = List.of();
        return new AuthResponseVo(ACCOUNT_ID, LocaleType.EN, authorities);
    }
}

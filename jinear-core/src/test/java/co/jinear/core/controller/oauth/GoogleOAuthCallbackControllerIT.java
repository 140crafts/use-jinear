package co.jinear.core.controller.oauth;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.configuration.FakeGoogleAuthClient;
import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.model.request.auth.LoginWithPasswordRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.auth.AuthRedirectInfoResponse;
import co.jinear.core.system.JwtHelper;
import co.jinear.core.system.gcloud.auth.model.response.TokenInfoResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/account_add.sql", "classpath:sql/google_login_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/google_login_revert.sql", "classpath:sql/account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class GoogleOAuthCallbackControllerIT extends BaseIT {

    private static final String LOGIN_CALLBACK_URL = "/v1/oauth/google/callback/login";
    private static final String ATTACH_CALENDAR_CALLBACK_URL = "/v1/oauth/google/callback/attach-calendar";
    private static final String ATTACH_MAIL_CALLBACK_URL = "/v1/oauth/google/callback/attach-mail";
    private static final String LOGIN_REDIRECT_INFO_URL = "/v1/oauth/google/redirect-info/login";
    private static final String STATE_TOKEN = "it-state-token";
    private static final String OTHER_STATE_TOKEN = "it-other-state-token";
    private static final String HOME_URL = "https://app.jinear.test/";
    private static final String MOBILE_CSRF = "it-mobile-csrf";
    private static final String PASSWORD_LOGIN_URL = "/v1/auth/password/email";
    private static final String GOOGLE_CODE = "it-google-code";
    private static final String GOOGLE_SCOPE = "openid email profile";
    private static final String GOOGLE_CLIENT_ID = "it";
    private static final String OTHER_GOOGLE_CLIENT_ID = "another-google-client";
    private static final String GOOGLE_SUBJECT = "it-google-subject";
    private static final String EMAIL_VERIFIED = "true";
    private static final String EMAIL_NOT_VERIFIED = "false";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String CONNECTED_GOOGLE_EMAIL = "connected-calendar@jinear.test";
    private static final String UNKNOWN_GOOGLE_SCOPE = "https://www.googleapis.com/auth/gmail.readonly";
    private static final int PROVIDER_GOOGLE_VALUE = 0;
    private static final int CALENDAR_INTEGRATION_SCOPE_VALUE = 2;
    private static final int LOGIN_INTEGRATION_SCOPE_VALUE = 0;
    private static final int GRANTED_SCOPE_COUNT = 3;
    private static final String UNCONFIRMED_ACCOUNT_ID = "it-account-unconfirmed";
    private static final String OWNER_EMAIL = "owner@jinear.test";
    private static final String OWNER_EMAIL_WITH_CAPITAL_LETTER = "Owner@jinear.test";
    private static final String UNCONFIRMED_EMAIL = "unconfirmed@jinear.test";
    private static final String NEW_EMAIL = "newcomer@jinear.test";
    private static final String NEW_EMAIL_WITH_CAPITAL_LETTERS = "NewComer@Jinear.test";
    private static final String PASSWORD = "it-password";

    @Autowired
    private FakeGoogleAuthClient fakeGoogleAuthClient;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void startWithNoTokenExchange() {
        fakeGoogleAuthClient.reset();
    }

    @AfterEach
    void resetGoogleIdentity() {
        fakeGoogleAuthClient.reset();
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_login_revert.sql")
    void should_refuse_google_login_when_sign_in_with_google_is_disabled() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(NEW_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countAccounts(NEW_EMAIL)).isZero();
    }

    @Test
    void should_refuse_password_set_before_email_ownership_after_google_login() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(UNCONFIRMED_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> googleLogin = loginWithGoogle();
        EntityExchangeResult<BaseResponse> passwordLogin = loginWithPassword(UNCONFIRMED_EMAIL, PASSWORD);

        assertThat(googleLogin.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countGoogleSessions(UNCONFIRMED_ACCOUNT_ID)).isEqualTo(1);
        assertThat(passwordLogin.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        Boolean emailConfirmed = jdbcTemplate.queryForObject("SELECT email_confirmed FROM account WHERE account_id = ?", Boolean.class, UNCONFIRMED_ACCOUNT_ID);
        assertThat(emailConfirmed).isTrue();
    }

    @Test
    void should_log_in_to_password_account_without_creating_a_second_account() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> googleLogin = loginWithGoogle();
        EntityExchangeResult<BaseResponse> passwordLogin = loginWithPassword(OWNER_EMAIL, PASSWORD);

        assertThat(googleLogin.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isEqualTo(1);
        assertThat(countAccounts(OWNER_EMAIL)).isEqualTo(1);
        assertThat(passwordLogin.getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_log_in_to_password_account_when_google_email_differs_only_in_letter_case() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL_WITH_CAPITAL_LETTER, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> googleLogin = loginWithGoogle();

        assertThat(googleLogin.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isEqualTo(1);
        assertThat(countAccountsWithEmailInAnyLetterCase(OWNER_EMAIL)).isEqualTo(1);
    }

    @Test
    void should_refuse_google_login_when_token_belongs_to_another_client() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, OTHER_GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_not_log_in_to_existing_account_when_google_email_is_not_verified() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_NOT_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_not_create_account_when_google_email_is_not_verified() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(NEW_EMAIL, EMAIL_NOT_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(countAccounts(NEW_EMAIL)).isZero();
    }

    @Test
    void should_create_a_confirmed_account_and_log_in_when_the_google_email_is_new() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(NEW_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseHeaders().getLocation().toString()).isEqualTo(HOME_URL);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countAccounts(NEW_EMAIL)).isEqualTo(1);
        Boolean emailConfirmed = jdbcTemplate.queryForObject("SELECT email_confirmed FROM account WHERE email = ?", Boolean.class, NEW_EMAIL);
        assertThat(emailConfirmed).isTrue();
    }

    @Test
    void should_create_an_account_with_an_auto_generated_password_that_needs_no_change_when_the_google_email_is_new() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(NEW_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        String newAccountId = jdbcTemplate.queryForObject("SELECT account_id FROM account WHERE email = ?", String.class, NEW_EMAIL);
        Boolean passwordAutoGenerated = jdbcTemplate.queryForObject("SELECT auto_generated FROM account_password WHERE account_id = ?", Boolean.class, newAccountId);
        Boolean passwordChangeRequired = jdbcTemplate.queryForObject("SELECT change_required FROM account_password WHERE account_id = ?", Boolean.class, newAccountId);
        assertThat(passwordAutoGenerated).isTrue();
        assertThat(passwordChangeRequired).isFalse();
    }

    @Test
    void should_create_one_account_with_lower_case_email_when_new_google_email_has_capital_letters() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(NEW_EMAIL_WITH_CAPITAL_LETTERS, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> firstLogin = loginWithGoogle();
        EntityExchangeResult<String> secondLogin = loginWithGoogle();

        assertThat(firstLogin.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(secondLogin.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countAccounts(NEW_EMAIL)).isEqualTo(1);
        assertThat(countAccountsWithEmailInAnyLetterCase(NEW_EMAIL)).isEqualTo(1);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_revert.sql")
    void should_not_create_account_with_google_login_when_registration_is_closed() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(NEW_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countAccounts(NEW_EMAIL)).isZero();
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_revert.sql")
    void should_log_in_existing_account_with_google_when_registration_is_closed() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isEqualTo(1);
    }

    @Test
    void should_redirect_to_the_home_page_and_set_the_session_cookie_for_an_existing_account() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseHeaders().getLocation().toString()).isEqualTo(HOME_URL);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
    }

    @Test
    void should_keep_one_google_identity_when_the_same_account_logs_in_twice() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        loginWithGoogle();
        loginWithGoogle();

        Integer googleUserInfoCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM google_user_info WHERE email = ?", Integer.class, OWNER_EMAIL);
        assertThat(googleUserInfoCount).isEqualTo(1);
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isEqualTo(2);
        assertThat(countAccounts(OWNER_EMAIL)).isEqualTo(1);
    }

    @Test
    void should_log_in_with_the_state_and_the_state_cookie_of_the_login_redirect_info() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        EntityExchangeResult<AuthRedirectInfoResponse> redirectInfo = retrieveLoginRedirectInfo();
        String state = extractState(redirectInfo);
        String stateCookieToken = extractStateCookieToken(redirectInfo);

        EntityExchangeResult<String> result = loginWithGoogle(GOOGLE_SCOPE, state, stateCookieToken);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isEqualTo(1);
    }

    @Test
    void should_refuse_a_google_login_whose_state_was_started_in_another_browser() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        EntityExchangeResult<AuthRedirectInfoResponse> otherBrowserRedirectInfo = retrieveLoginRedirectInfo();
        EntityExchangeResult<AuthRedirectInfoResponse> ownBrowserRedirectInfo = retrieveLoginRedirectInfo();
        String otherBrowserState = extractState(otherBrowserRedirectInfo);
        String ownBrowserStateCookieToken = extractStateCookieToken(ownBrowserRedirectInfo);

        EntityExchangeResult<String> result = loginWithGoogle(GOOGLE_SCOPE, otherBrowserState, ownBrowserStateCookieToken);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    void should_refuse_a_google_login_without_the_state_cookie_of_the_browser() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String state = buildLoginState(STATE_TOKEN);

        EntityExchangeResult<String> result = loginWithGoogle(GOOGLE_SCOPE, state, null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    void should_refuse_a_google_login_when_the_state_token_does_not_match_the_state_cookie() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String state = buildLoginState(STATE_TOKEN);

        EntityExchangeResult<String> result = loginWithGoogle(GOOGLE_SCOPE, state, OTHER_STATE_TOKEN);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    void should_refuse_a_google_login_without_a_state() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle(GOOGLE_SCOPE, null, STATE_TOKEN);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    void should_clear_the_state_cookie_after_a_google_login() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        ResponseCookie stateCookie = result.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE);
        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(stateCookie).isNotNull();
        assertThat(stateCookie.getValue()).isEmpty();
        assertThat(stateCookie.getMaxAge()).isZero();
    }

    @Test
    void should_refuse_calendar_attach_without_the_state_cookie_of_the_browser() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = attach(ATTACH_CALENDAR_CALLBACK_URL, WORKSPACE_ID, GOOGLE_SCOPE, null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countGoogleUserInfo(CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(countCalendars(WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    void should_refuse_calendar_attach_when_the_state_token_does_not_match_the_state_cookie() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = attach(ATTACH_CALENDAR_CALLBACK_URL, WORKSPACE_ID, GOOGLE_SCOPE, OTHER_STATE_TOKEN);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countGoogleUserInfo(CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(countCalendars(WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_calendar_flag_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/google_calendar_flag_revert.sql")
    void should_refuse_mail_attach_without_the_state_cookie_of_the_browser() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = attach(ATTACH_MAIL_CALLBACK_URL, WORKSPACE_ID, GOOGLE_SCOPE, null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countGoogleUserInfo(CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(fakeGoogleAuthClient.countTokenExchanges()).isZero();
    }

    @Test
    void should_log_in_with_the_auth_cookie_when_an_old_state_asks_for_the_mobile_app_login() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String oldMobileAppLoginState = "{\"appLogin\":true,\"csrf\":\"" + MOBILE_CSRF + "\",\"stateToken\":\"" + STATE_TOKEN + "\"}";

        EntityExchangeResult<String> result = loginWithGoogle(GOOGLE_SCOPE, oldMobileAppLoginState, STATE_TOKEN);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseHeaders().getLocation().toString()).isEqualTo(HOME_URL);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isEqualTo(1);
        Integer singleUseLoginTokenCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM token WHERE related_object = ? AND token_type = 'SINGLE_USE_LOGIN_TOKEN'", Integer.class, OWNER_ACCOUNT_ID);
        assertThat(singleUseLoginTokenCount).isZero();
    }

    @Test
    @Disabled("JIN-633")
    void should_refuse_a_login_whose_code_is_longer_than_the_limit() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String oversizedCode = "c".repeat(4049);

        EntityExchangeResult<String> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(LOGIN_CALLBACK_URL)
                        .queryParam("code", oversizedCode)
                        .queryParam("scope", GOOGLE_SCOPE)
                        .build())
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    @Disabled("JIN-633")
    void should_answer_a_login_without_a_code_with_a_client_error() {
        EntityExchangeResult<String> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(LOGIN_CALLBACK_URL)
                        .queryParam("scope", GOOGLE_SCOPE)
                        .build())
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_calendar_attach_callback_without_a_session() {
        EntityExchangeResult<String> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(ATTACH_CALENDAR_CALLBACK_URL)
                        .queryParam("code", GOOGLE_CODE)
                        .queryParam("scope", GOOGLE_SCOPE)
                        .queryParam("state", "{state}")
                        .build(Map.of("state", "{\"workspaceId\":\"it-workspace\"}")))
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_attach_calendar_and_store_google_connection_for_a_workspace_member() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = attachCalendar(WORKSPACE_ID, GOOGLE_SCOPE);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseHeaders().getLocation().toString()).isEqualTo(HOME_URL);
        assertThat(countGoogleUserInfo(CONNECTED_GOOGLE_EMAIL)).isEqualTo(1);
        assertThat(countActiveGoogleScopes()).isEqualTo(GRANTED_SCOPE_COUNT);
        assertThat(countIntegrationScopes(MEMBER_ACCOUNT_ID, CALENDAR_INTEGRATION_SCOPE_VALUE)).isEqualTo(1);
        assertThat(countCalendars(WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isEqualTo(1);
    }

    @Test
    void should_store_google_tokens_encrypted_when_calendar_is_attached() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        attachCalendar(WORKSPACE_ID, GOOGLE_SCOPE);

        Map<String, Object> storedToken = jdbcTemplate.queryForMap("SELECT access_token, refresh_token, id_token, token_type FROM google_token");
        assertThat(storedToken.get("access_token")).isNotEqualTo("it-google-access-token");
        assertThat(storedToken.get("refresh_token")).isNotEqualTo("it-google-refresh-token");
        assertThat(storedToken.get("id_token")).isNotEqualTo("it-google-id-token");
        assertThat(storedToken.get("token_type")).isEqualTo("Bearer");
    }

    @Test
    void should_keep_one_calendar_and_one_integration_when_calendar_is_attached_twice() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        attachCalendar(WORKSPACE_ID, GOOGLE_SCOPE);
        attachCalendar(WORKSPACE_ID, GOOGLE_SCOPE);

        Integer integrationInfoCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM integration_info WHERE account_id = ? AND provider = ?", Integer.class, MEMBER_ACCOUNT_ID, PROVIDER_GOOGLE_VALUE);
        Integer googleTokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM google_token", Integer.class);
        assertThat(integrationInfoCount).isEqualTo(1);
        assertThat(googleTokenCount).isEqualTo(1);
        assertThat(countCalendars(WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isEqualTo(1);
        assertThat(countActiveGoogleScopes()).isEqualTo(GRANTED_SCOPE_COUNT);
    }

    @Test
    void should_replace_granted_scopes_instead_of_duplicating_them_when_the_same_account_logs_in_twice() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        loginWithGoogle();
        loginWithGoogle();

        Integer totalScopeCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM google_token_scope", Integer.class);
        assertThat(countActiveGoogleScopes()).isEqualTo(GRANTED_SCOPE_COUNT);
        assertThat(totalScopeCount).isEqualTo(GRANTED_SCOPE_COUNT * 2);
        assertThat(countIntegrationScopes(OWNER_ACCOUNT_ID, LOGIN_INTEGRATION_SCOPE_VALUE)).isEqualTo(1);
    }

    @Test
    void should_refuse_calendar_attach_for_a_workspace_the_account_is_not_in() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = attachCalendar(OUTSIDER_WORKSPACE_ID, GOOGLE_SCOPE);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(countGoogleUserInfo(CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(countCalendars(OUTSIDER_WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isZero();
    }

    @Test
    void should_refuse_calendar_attach_when_the_token_belongs_to_another_client() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, OTHER_GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = attachCalendar(WORKSPACE_ID, GOOGLE_SCOPE);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countGoogleUserInfo(CONNECTED_GOOGLE_EMAIL)).isZero();
        assertThat(countCalendars(WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isZero();
    }

    @Test
    void should_log_in_when_google_returns_a_scope_that_jinear_does_not_know() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String scopesWithUnknownScope = GOOGLE_SCOPE + " " + UNKNOWN_GOOGLE_SCOPE;
        String state = buildLoginState(STATE_TOKEN);

        EntityExchangeResult<String> result = loginWithGoogle(scopesWithUnknownScope, state, STATE_TOKEN);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
        assertThat(countActiveGoogleScopes()).isEqualTo(GRANTED_SCOPE_COUNT);
    }

    @Test
    void should_attach_calendar_when_google_returns_a_scope_that_jinear_does_not_know() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(CONNECTED_GOOGLE_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String scopesWithUnknownScope = GOOGLE_SCOPE + " " + UNKNOWN_GOOGLE_SCOPE;

        EntityExchangeResult<String> result = attachCalendar(WORKSPACE_ID, scopesWithUnknownScope);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        assertThat(countActiveGoogleScopes()).isEqualTo(GRANTED_SCOPE_COUNT);
        assertThat(countCalendars(WORKSPACE_ID, MEMBER_ACCOUNT_ID, CONNECTED_GOOGLE_EMAIL)).isEqualTo(1);
    }

    private EntityExchangeResult<String> attachCalendar(String workspaceId, String scopes) {
        return attach(ATTACH_CALENDAR_CALLBACK_URL, workspaceId, scopes, STATE_TOKEN);
    }

    private EntityExchangeResult<String> attach(String callbackUrl, String workspaceId, String scopes, String stateCookieToken) {
        String state = "{\"workspaceId\":\"" + workspaceId + "\",\"stateToken\":\"" + STATE_TOKEN + "\"}";
        return restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(callbackUrl)
                        .queryParam("code", GOOGLE_CODE)
                        .queryParam("scope", scopes)
                        .queryParam("state", "{state}")
                        .build(Map.of("state", state)))
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .headers(headers -> addStateCookie(headers, stateCookieToken))
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }

    private Integer countAccountsWithEmailInAnyLetterCase(String email) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account WHERE LOWER(email) = LOWER(?)", Integer.class, email);
    }

    private Integer countGoogleUserInfo(String email) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM google_user_info WHERE email = ?", Integer.class, email);
    }

    private Integer countActiveGoogleScopes() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM google_token_scope WHERE passive_id IS NULL", Integer.class);
    }

    private Integer countIntegrationScopes(String accountId, int scopeValue) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM integration_scope s JOIN integration_info i ON s.integration_info_id = i.integration_info_id WHERE i.account_id = ? AND s.scope = ? AND s.passive_id IS NULL", Integer.class, accountId, scopeValue);
    }

    private Integer countCalendars(String workspaceId, String accountId, String name) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM calendar WHERE workspace_id = ? AND initialized_by = ? AND name = ? AND integration_info_id IS NOT NULL", Integer.class, workspaceId, accountId, name);
    }

    private EntityExchangeResult<String> loginWithGoogle() {
        String state = buildLoginState(STATE_TOKEN);
        return loginWithGoogle(GOOGLE_SCOPE, state, STATE_TOKEN);
    }

    private EntityExchangeResult<String> loginWithGoogle(String scope, String state, String stateCookieToken) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path(LOGIN_CALLBACK_URL)
                            .queryParam("code", GOOGLE_CODE)
                            .queryParam("scope", "{scope}");
                    if (state != null) {
                        uriBuilder.queryParam("state", "{state}");
                    }
                    return uriBuilder.build(Map.of("scope", scope, "state", Objects.requireNonNullElse(state, "")));
                })
                .headers(headers -> addStateCookie(headers, stateCookieToken))
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }

    private EntityExchangeResult<AuthRedirectInfoResponse> retrieveLoginRedirectInfo() {
        return restTestClient.get()
                .uri(LOGIN_REDIRECT_INFO_URL)
                .exchange()
                .expectBody(AuthRedirectInfoResponse.class)
                .returnResult();
    }

    private String extractState(EntityExchangeResult<AuthRedirectInfoResponse> redirectInfo) {
        String redirectUrl = redirectInfo.getResponseBody().getRedirectUrl();
        MultiValueMap<String, String> queryParams = UriComponentsBuilder.fromUriString(redirectUrl).build().getQueryParams();
        String encodedState = queryParams.getFirst("state");
        return URLDecoder.decode(encodedState, StandardCharsets.UTF_8);
    }

    private String extractStateCookieToken(EntityExchangeResult<AuthRedirectInfoResponse> redirectInfo) {
        ResponseCookie stateCookie = redirectInfo.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE);
        return stateCookie.getValue();
    }

    private String buildLoginState(String stateToken) {
        return "{\"stateToken\":\"" + stateToken + "\"}";
    }

    private void addStateCookie(HttpHeaders headers, String stateCookieToken) {
        if (stateCookieToken != null) {
            headers.add(HttpHeaders.COOKIE, AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE + "=" + stateCookieToken);
        }
    }

    private EntityExchangeResult<BaseResponse> loginWithPassword(String email, String password) {
        LoginWithPasswordRequest request = new LoginWithPasswordRequest();
        request.setEmail(email);
        request.setPassword(password);
        return restTestClient.post()
                .uri(PASSWORD_LOGIN_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private Integer countAccounts(String email) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account WHERE email = ?", Integer.class, email);
    }

    private Integer countGoogleSessions(String accountId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM session_info WHERE account_id = ? AND provider = 'OAUTH_MAIL'", Integer.class, accountId);
    }

    private TokenInfoResponse buildTokenInfoResponse(String email, String emailVerified, String audience) {
        TokenInfoResponse tokenInfoResponse = new TokenInfoResponse();
        tokenInfoResponse.setIss("https://accounts.google.com");
        tokenInfoResponse.setAud(audience);
        tokenInfoResponse.setAzp(audience);
        tokenInfoResponse.setSub(GOOGLE_SUBJECT);
        tokenInfoResponse.setEmail(email);
        tokenInfoResponse.setEmailVerified(emailVerified);
        tokenInfoResponse.setName("IT Google User");
        tokenInfoResponse.setGivenName("IT");
        tokenInfoResponse.setFamilyName("Google User");
        tokenInfoResponse.setLocale("en");
        return tokenInfoResponse;
    }
}

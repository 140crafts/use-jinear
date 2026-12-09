package co.jinear.core.controller.oauth;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.configuration.FakeGoogleAuthClient;
import co.jinear.core.model.request.auth.LoginWithPasswordRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.system.JwtHelper;
import co.jinear.core.system.gcloud.auth.model.response.TokenInfoResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/account_add.sql", "classpath:sql/google_login_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/google_login_revert.sql", "classpath:sql/account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class GoogleOAuthCallbackControllerIT extends BaseIT {

    private static final String LOGIN_CALLBACK_URL = "/v1/oauth/google/callback/login";
    private static final String ATTACH_CALENDAR_CALLBACK_URL = "/v1/oauth/google/callback/attach-calendar";
    private static final String HOME_URL = "https://app.jinear.test/";
    private static final String MOBILE_REDIRECT_URL = "https://app.jinear.test/mobile-redirect";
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
    private static final String UNCONFIRMED_ACCOUNT_ID = "it-account-unconfirmed";
    private static final String OWNER_EMAIL = "owner@jinear.test";
    private static final String UNCONFIRMED_EMAIL = "unconfirmed@jinear.test";
    private static final String NEW_EMAIL = "newcomer@jinear.test";
    private static final String PASSWORD = "it-password";

    @Autowired
    private FakeGoogleAuthClient fakeGoogleAuthClient;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
    void should_refuse_google_login_when_token_belongs_to_another_client() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, OTHER_GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    @Disabled("JIN-623")
    void should_not_log_in_to_existing_account_when_google_email_is_not_verified() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_NOT_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);

        EntityExchangeResult<String> result = loginWithGoogle();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    @Disabled("JIN-623")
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
    void should_hand_a_single_use_token_to_the_mobile_app_instead_of_a_cookie() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String state = "{\"appLogin\":true,\"csrf\":\"" + MOBILE_CSRF + "\"}";

        EntityExchangeResult<String> result = loginWithGoogle(state);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FOUND);
        String location = result.getResponseHeaders().getLocation().toString();
        assertThat(location).startsWith(MOBILE_REDIRECT_URL + "&u=");
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        String uniqueToken = location.substring((MOBILE_REDIRECT_URL + "&u=").length());
        Map<String, Object> storedToken = jdbcTemplate.queryForMap(
                "SELECT related_object, token_type, common_token FROM token WHERE unique_token = ?", uniqueToken);
        assertThat(storedToken)
                .containsEntry("related_object", OWNER_ACCOUNT_ID)
                .containsEntry("token_type", "SINGLE_USE_LOGIN_TOKEN")
                .containsEntry("common_token", MOBILE_CSRF);
        assertThat(countGoogleSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_a_mobile_login_with_another_clients_google_token() {
        TokenInfoResponse tokenInfoResponse = buildTokenInfoResponse(OWNER_EMAIL, EMAIL_VERIFIED, OTHER_GOOGLE_CLIENT_ID);
        fakeGoogleAuthClient.returnTokenInfo(tokenInfoResponse);
        String state = "{\"appLogin\":true,\"csrf\":\"" + MOBILE_CSRF + "\"}";

        EntityExchangeResult<String> result = loginWithGoogle(state);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer tokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM token WHERE related_object = ?", Integer.class, OWNER_ACCOUNT_ID);
        assertThat(tokenCount).isZero();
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

    private EntityExchangeResult<String> loginWithGoogle() {
        return loginWithGoogle(null);
    }

    private EntityExchangeResult<String> loginWithGoogle(String state) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path(LOGIN_CALLBACK_URL)
                            .queryParam("code", GOOGLE_CODE)
                            .queryParam("scope", GOOGLE_SCOPE);
                    if (state != null) {
                        uriBuilder.queryParam("state", "{state}");
                    }
                    return uriBuilder.build(Map.of("state", Objects.requireNonNullElse(state, "")));
                })
                .exchange()
                .expectBody(String.class)
                .returnResult();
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

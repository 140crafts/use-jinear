package co.jinear.core.controller.auth;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.auth.AuthCompleteRequest;
import co.jinear.core.model.request.auth.AuthInitializeRequest;
import co.jinear.core.model.request.auth.LoginWithAppleRequest;
import co.jinear.core.model.request.auth.LoginWithPasswordRequest;
import co.jinear.core.model.request.auth.SingleUseTokenLoginRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountRetrieveResponse;
import co.jinear.core.model.response.auth.AuthInitializeResponse;
import co.jinear.core.model.response.auth.AuthResponse;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/account_add.sql", "classpath:sql/auth_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/auth_revert.sql", "classpath:sql/account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
class AuthControllerIT extends BaseIT {

    private static final String AUTH_BASE_URL = "/v1/auth";
    private static final String ACCOUNT_URL = "/v1/account";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String UNCONFIRMED_ACCOUNT_ID = "it-account-unconfirmed";
    private static final String OWNER_EMAIL = "owner@jinear.test";
    private static final String MEMBER_EMAIL = "member@jinear.test";
    private static final String UNCONFIRMED_EMAIL = "unconfirmed@jinear.test";
    private static final String NEW_EMAIL = "newcomer@jinear.test";
    private static final String PASSWORD = "it-password";
    private static final String TIME_ZONE = "GMT+03:00";
    private static final String SINGLE_USE_UNIQUE_TOKEN = "it-single-use-unique-token";
    private static final String SINGLE_USE_COMMON_TOKEN = "it-single-use-common-token";
    private static final String EXPIRED_SINGLE_USE_UNIQUE_TOKEN = "it-expired-unique-token";
    private static final String EXPIRED_EMAIL_LOGIN_CSRF = "it-expired-email-login-csrf";
    private static final String EXPIRED_EMAIL_LOGIN_CODE = "123456";
    private static final String NEWCOMER_EMAIL_LOGIN_CSRF = "it-newcomer-email-login-csrf";
    private static final String NEWCOMER_EMAIL_LOGIN_CODE = "654321";
    private static final String WRONG_CODE = "wrong-code";
    private static final long ATTEMPT_PENALTY_MILLIS = 600000L;
    private static final String BAD_CREDENTIALS_ERROR_CODE = "401";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String VALIDATION_FAIL_ERROR_CODE = "99997";
    private static final String REGISTRATION_CLOSED_ERROR_CODE = "16006";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_login_with_password_and_set_jwt_cookie() {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(OWNER_EMAIL, PASSWORD);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String token = result.getResponseBody().getToken();
        assertThat(token).isNotBlank();
        ResponseCookie jwtCookie = result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE);
        assertThat(jwtCookie.getValue()).isEqualTo(token);
        assertThat(jwtCookie.isHttpOnly()).isTrue();
        assertThat(jwtCookie.getPath()).isEqualTo("/");
        assertThat(jwtCookie.getMaxAge()).isEqualTo(Duration.ofDays(JwtHelper.JWT_TOKEN_VALIDITY));
        String provider = jdbcTemplate.queryForObject("SELECT provider FROM session_info WHERE account_id = ?", String.class, OWNER_ACCOUNT_ID);
        assertThat(provider).isEqualTo(ProviderType.PASSWORD_MAIL.name());
    }

    @Test
    void should_retrieve_current_account_with_cookie_from_password_login() {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(OWNER_EMAIL, PASSWORD);
        EntityExchangeResult<AuthResponse> loginResult = restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();
        ResponseCookie jwtCookie = loginResult.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE);

        EntityExchangeResult<AccountRetrieveResponse> result = restTestClient.get()
                .uri(ACCOUNT_URL)
                .cookie(JwtHelper.JWT_COOKIE, jwtCookie.getValue())
                .exchange()
                .expectBody(AccountRetrieveResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getAccountDto().getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        String sessionInfoId = jdbcTemplate.queryForObject("SELECT session_info_id FROM session_info WHERE account_id = ?", String.class, OWNER_ACCOUNT_ID);
        assertThat(result.getResponseBody().getSessionId()).isEqualTo(sessionInfoId);
    }

    @Test
    void should_update_locale_and_time_zone_on_password_login() {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(OWNER_EMAIL, PASSWORD);
        request.setLocale(LocaleType.TR);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String localeType = jdbcTemplate.queryForObject("SELECT locale_type FROM account WHERE account_id = ?", String.class, OWNER_ACCOUNT_ID);
        String timeZone = jdbcTemplate.queryForObject("SELECT time_zone FROM account WHERE account_id = ?", String.class, OWNER_ACCOUNT_ID);
        assertThat(localeType).isEqualTo(LocaleType.TR.name());
        assertThat(timeZone).isEqualTo(TIME_ZONE);
    }

    @Test
    void should_login_with_password_when_email_is_not_confirmed_and_mail_is_not_configured() {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(UNCONFIRMED_EMAIL, PASSWORD);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer sessionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM session_info WHERE account_id = ?", Integer.class, UNCONFIRMED_ACCOUNT_ID);
        assertThat(sessionCount).isEqualTo(1);
    }

    @Test
    void should_refuse_password_login_when_password_is_wrong() {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(OWNER_EMAIL, "wrong-password");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(BAD_CREDENTIALS_ERROR_CODE);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        Integer sessionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM session_info", Integer.class);
        assertThat(sessionCount).isZero();
    }

    @Test
    void should_refuse_password_login_when_password_is_blank() {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(OWNER_EMAIL, "");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_initialize_email_otp_login_without_returning_the_code() {
        AuthInitializeRequest request = new AuthInitializeRequest();
        request.setEmail(OWNER_EMAIL);

        EntityExchangeResult<AuthInitializeResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/initialize")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthInitializeResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AuthInitializeResponse response = result.getResponseBody();
        assertThat(response.getEmail()).isEqualTo(OWNER_EMAIL);
        assertThat(response.getCsrf()).isNotBlank();
        assertThat(response.getCode()).isNull();
        String relatedObject = jdbcTemplate.queryForObject("SELECT related_object FROM token WHERE unique_token = ? AND token_type = 'EMAIL_LOGIN'", String.class, response.getCsrf());
        String loginCode = readLoginCode(response.getCsrf());
        assertThat(relatedObject).isEqualTo(OWNER_EMAIL);
        assertThat(loginCode).matches("\\d{6}");
    }

    @Test
    void should_return_same_csrf_when_email_otp_login_is_initialized_twice() {
        AuthInitializeRequest request = new AuthInitializeRequest();
        request.setEmail(OWNER_EMAIL);
        String firstCsrf = initializeEmailOtpLogin(OWNER_EMAIL);

        EntityExchangeResult<AuthInitializeResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/initialize")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthInitializeResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getCsrf()).isEqualTo(firstCsrf);
        Integer tokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM token WHERE related_object = ? AND token_type = 'EMAIL_LOGIN'", Integer.class, OWNER_EMAIL);
        assertThat(tokenCount).isEqualTo(1);
    }

    @Test
    void should_complete_email_otp_login_and_use_the_code() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(OWNER_EMAIL, csrf, loginCode);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String token = result.getResponseBody().getToken();
        assertThat(token).isNotBlank();
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE).getValue()).isEqualTo(token);
        String tokenPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM token WHERE unique_token = ?", String.class, csrf);
        String provider = jdbcTemplate.queryForObject("SELECT provider FROM session_info WHERE account_id = ?", String.class, OWNER_ACCOUNT_ID);
        String timeZone = jdbcTemplate.queryForObject("SELECT time_zone FROM account WHERE account_id = ?", String.class, OWNER_ACCOUNT_ID);
        assertThat(tokenPassiveId).isNotNull();
        assertThat(provider).isEqualTo(ProviderType.OTP_MAIL.name());
        assertThat(timeZone).isEqualTo(TIME_ZONE);
    }

    @Test
    void should_confirm_email_when_email_otp_login_completes_for_unconfirmed_account() {
        String csrf = initializeEmailOtpLogin(UNCONFIRMED_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(UNCONFIRMED_EMAIL, csrf, loginCode);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Boolean emailConfirmed = jdbcTemplate.queryForObject("SELECT email_confirmed FROM account WHERE account_id = ?", Boolean.class, UNCONFIRMED_ACCOUNT_ID);
        Boolean passwordAutoGenerated = jdbcTemplate.queryForObject("SELECT auto_generated FROM account_password WHERE account_id = ?", Boolean.class, UNCONFIRMED_ACCOUNT_ID);
        assertThat(emailConfirmed).isTrue();
        assertThat(passwordAutoGenerated).isTrue();
    }

    @Test
    void should_create_account_when_email_otp_login_completes_for_unknown_email() {
        String csrf = initializeEmailOtpLogin(NEW_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(NEW_EMAIL, csrf, loginCode);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String newAccountId = jdbcTemplate.queryForObject("SELECT account_id FROM account WHERE email = ?", String.class, NEW_EMAIL);
        Boolean emailConfirmed = jdbcTemplate.queryForObject("SELECT email_confirmed FROM account WHERE account_id = ?", Boolean.class, newAccountId);
        String username = jdbcTemplate.queryForObject("SELECT username FROM username WHERE related_object_id = ?", String.class, newAccountId);
        Integer ownedWorkspaceCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE account_id = ? AND role = 'OWNER'", Integer.class, newAccountId);
        assertThat(emailConfirmed).isTrue();
        assertThat(username).isEqualTo("newcomer");
        assertThat(ownedWorkspaceCount).isEqualTo(1);
    }

    @Test
    void should_refuse_email_otp_login_when_code_is_wrong_and_charge_an_attempt() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        Long expiresAtBefore = readTokenExpiresAt(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(OWNER_EMAIL, csrf, "wrong-code");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        Long expiresAtAfter = readTokenExpiresAt(csrf);
        String tokenPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM token WHERE unique_token = ?", String.class, csrf);
        assertThat(expiresAtAfter).isEqualTo(expiresAtBefore - ATTEMPT_PENALTY_MILLIS);
        assertThat(tokenPassiveId).isNull();
    }

    @Test
    void should_refuse_email_otp_login_when_code_was_already_used() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(OWNER_EMAIL, csrf, loginCode);
        restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @ParameterizedTest
    @EnumSource(value = ProviderType.class, names = "OTP_MAIL", mode = EnumSource.Mode.EXCLUDE)
    void should_not_login_with_email_only_when_email_otp_completion_names_another_provider(ProviderType providerType) {
        Map<String, String> requestBody = Map.of("email", OWNER_EMAIL, "provider", providerType.name());

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(requestBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        Integer sessionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM session_info WHERE account_id = ?", Integer.class, OWNER_ACCOUNT_ID);
        assertThat(sessionCount).isZero();
    }

    @Test
    void should_not_create_account_when_email_otp_completion_names_oauth_mail_provider() {
        Map<String, String> requestBody = Map.of("email", NEW_EMAIL, "provider", ProviderType.OAUTH_MAIL.name());

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(requestBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        Integer accountCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account WHERE email = ?", Integer.class, NEW_EMAIL);
        assertThat(accountCount).isZero();
    }

    @Test
    void should_log_in_only_to_code_owner_when_email_otp_completion_names_another_email() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(MEMBER_EMAIL, csrf, loginCode);

        EntityExchangeResult<BaseResponse> result = completeEmailOtpLogin(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(countSessions(OWNER_ACCOUNT_ID)).isEqualTo(1);
        assertThat(countSessions(MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_correct_email_otp_code_after_three_wrong_codes() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest wrongRequest = buildAuthCompleteRequest(OWNER_EMAIL, csrf, WRONG_CODE);
        AuthCompleteRequest request = buildAuthCompleteRequest(OWNER_EMAIL, csrf, loginCode);
        completeEmailOtpLogin(wrongRequest);
        completeEmailOtpLogin(wrongRequest);
        completeEmailOtpLogin(wrongRequest);

        EntityExchangeResult<BaseResponse> result = completeEmailOtpLogin(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countSessions(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_expired_email_otp_code() {
        AuthCompleteRequest request = buildAuthCompleteRequest(MEMBER_EMAIL, EXPIRED_EMAIL_LOGIN_CSRF, EXPIRED_EMAIL_LOGIN_CODE);

        EntityExchangeResult<BaseResponse> result = completeEmailOtpLogin(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(countSessions(MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_email_otp_completion_with_single_use_login_token() {
        AuthCompleteRequest request = buildAuthCompleteRequest(MEMBER_EMAIL, SINGLE_USE_UNIQUE_TOKEN, SINGLE_USE_COMMON_TOKEN);

        EntityExchangeResult<BaseResponse> result = completeEmailOtpLogin(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(countSessions(MEMBER_ACCOUNT_ID)).isZero();
        String tokenPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM token WHERE unique_token = ?", String.class, SINGLE_USE_UNIQUE_TOKEN);
        assertThat(tokenPassiveId).isNull();
    }

    @Test
    void should_refuse_single_use_token_login_with_email_otp_token() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        String loginCode = readLoginCode(csrf);
        SingleUseTokenLoginRequest request = new SingleUseTokenLoginRequest();
        request.setUniqueToken(csrf);
        request.setCommonToken(loginCode);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/single-use-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(countSessions(OWNER_ACCOUNT_ID)).isZero();
        String tokenPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM token WHERE unique_token = ?", String.class, csrf);
        assertThat(tokenPassiveId).isNull();
    }

    @Test
    @Disabled("JIN-625")
    void should_refuse_single_use_token_login_when_common_token_does_not_match() {
        SingleUseTokenLoginRequest request = buildSingleUseTokenLoginRequest(SINGLE_USE_UNIQUE_TOKEN);
        request.setCommonToken("another-common-token");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/single-use-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNull();
        assertThat(countSessions(MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_password_set_before_email_ownership_after_email_otp_login() {
        String csrf = initializeEmailOtpLogin(UNCONFIRMED_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(UNCONFIRMED_EMAIL, csrf, loginCode);
        completeEmailOtpLogin(request);

        EntityExchangeResult<BaseResponse> result = loginWithPassword(UNCONFIRMED_EMAIL, PASSWORD);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(BAD_CREDENTIALS_ERROR_CODE);
        assertThat(countSessions(UNCONFIRMED_ACCOUNT_ID)).isEqualTo(1);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_revert.sql")
    void should_not_create_account_with_email_otp_code_when_registration_is_closed() {
        AuthCompleteRequest request = buildAuthCompleteRequest(NEW_EMAIL, NEWCOMER_EMAIL_LOGIN_CSRF, NEWCOMER_EMAIL_LOGIN_CODE);

        EntityExchangeResult<BaseResponse> result = completeEmailOtpLogin(request);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(REGISTRATION_CLOSED_ERROR_CODE);
        Integer accountCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account WHERE email = ?", Integer.class, NEW_EMAIL);
        assertThat(accountCount).isZero();
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_registration_closed_revert.sql")
    void should_log_in_existing_account_with_email_otp_code_when_registration_is_closed() {
        String csrf = initializeEmailOtpLogin(OWNER_EMAIL);
        String loginCode = readLoginCode(csrf);
        AuthCompleteRequest request = buildAuthCompleteRequest(OWNER_EMAIL, csrf, loginCode);

        EntityExchangeResult<BaseResponse> result = completeEmailOtpLogin(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE)).isNotNull();
    }

    @Test
    void should_login_with_single_use_token_and_use_the_token() {
        SingleUseTokenLoginRequest request = buildSingleUseTokenLoginRequest(SINGLE_USE_UNIQUE_TOKEN);

        EntityExchangeResult<AuthResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/single-use-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String token = result.getResponseBody().getToken();
        assertThat(result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE).getValue()).isEqualTo(token);
        String tokenPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM token WHERE token_id = 'it-token-single-use'", String.class);
        String provider = jdbcTemplate.queryForObject("SELECT provider FROM session_info WHERE account_id = ?", String.class, MEMBER_ACCOUNT_ID);
        assertThat(tokenPassiveId).isNotNull();
        assertThat(provider).isEqualTo(ProviderType.SINGLE_USE_LOGIN_TOKEN.name());
    }

    @Test
    void should_refuse_single_use_token_login_when_token_was_already_used() {
        SingleUseTokenLoginRequest request = buildSingleUseTokenLoginRequest(SINGLE_USE_UNIQUE_TOKEN);
        restTestClient.post()
                .uri(AUTH_BASE_URL + "/single-use-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthResponse.class)
                .returnResult();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/single-use-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_single_use_token_login_when_token_is_expired() {
        SingleUseTokenLoginRequest request = buildSingleUseTokenLoginRequest(EXPIRED_SINGLE_USE_UNIQUE_TOKEN);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/single-use-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        Integer sessionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM session_info", Integer.class);
        assertThat(sessionCount).isZero();
    }

    @Test
    void should_refuse_apple_login_when_sign_in_with_apple_is_disabled() {
        LoginWithAppleRequest request = new LoginWithAppleRequest();
        request.setCode("apple-code");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/sign-in-with-apple")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(VALIDATION_FAIL_ERROR_CODE);
    }

    @Test
    void should_logout_and_expire_jwt_cookie() {
        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/logout")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<ResponseCookie> jwtCookies = result.getResponseCookies().get(JwtHelper.JWT_COOKIE);
        assertThat(jwtCookies).isNotEmpty();
        assertThat(jwtCookies).allSatisfy(jwtCookie -> assertThat(jwtCookie.getMaxAge()).isEqualTo(Duration.ZERO));
    }

    @Test
    void should_refuse_logout_without_session() {
        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/logout")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<BaseResponse> completeEmailOtpLogin(AuthCompleteRequest request) {
        return restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/complete")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> loginWithPassword(String email, String password) {
        LoginWithPasswordRequest request = buildLoginWithPasswordRequest(email, password);
        return restTestClient.post()
                .uri(AUTH_BASE_URL + "/password/email")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private Integer countSessions(String accountId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM session_info WHERE account_id = ?", Integer.class, accountId);
    }

    private String initializeEmailOtpLogin(String email) {
        AuthInitializeRequest request = new AuthInitializeRequest();
        request.setEmail(email);
        EntityExchangeResult<AuthInitializeResponse> result = restTestClient.post()
                .uri(AUTH_BASE_URL + "/otp/email/initialize")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthInitializeResponse.class)
                .returnResult();
        return result.getResponseBody().getCsrf();
    }

    private String readLoginCode(String csrf) {
        return jdbcTemplate.queryForObject("SELECT common_token FROM token WHERE unique_token = ?", String.class, csrf);
    }

    private Long readTokenExpiresAt(String csrf) {
        return jdbcTemplate.queryForObject("SELECT expires_at FROM token WHERE unique_token = ?", Long.class, csrf);
    }

    private LoginWithPasswordRequest buildLoginWithPasswordRequest(String email, String password) {
        LoginWithPasswordRequest request = new LoginWithPasswordRequest();
        request.setEmail(email);
        request.setPassword(password);
        request.setTimeZone(TIME_ZONE);
        return request;
    }

    private AuthCompleteRequest buildAuthCompleteRequest(String email, String csrf, String code) {
        AuthCompleteRequest request = new AuthCompleteRequest();
        request.setEmail(email);
        request.setCsrf(csrf);
        request.setCode(code);
        request.setTimeZone(TIME_ZONE);
        return request;
    }

    private SingleUseTokenLoginRequest buildSingleUseTokenLoginRequest(String uniqueToken) {
        SingleUseTokenLoginRequest request = new SingleUseTokenLoginRequest();
        request.setUniqueToken(uniqueToken);
        request.setCommonToken(SINGLE_USE_COMMON_TOKEN);
        return request;
    }
}

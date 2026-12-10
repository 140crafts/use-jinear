package co.jinear.core.controller.oauth;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.manager.auth.AuthCookieManager;
import co.jinear.core.model.request.oauth.RetrieveMobileLoginRedirectInfoRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.auth.AuthRedirectInfoResponse;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/google_login_revert.sql", "classpath:sql/google_calendar_flag_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class GoogleOAuthRedirectInfoControllerIT extends BaseIT {

    private static final String LOGIN_URL = "/v1/oauth/google/redirect-info/login";
    private static final String MOBILE_LOGIN_URL = "/v1/oauth/google/redirect-info/mobile-login";
    private static final String ATTACH_MAIL_URL = "/v1/oauth/google/redirect-info/attach-mail";
    private static final String ATTACH_CALENDAR_URL = "/v1/oauth/google/redirect-info/attach-calendar";
    private static final String GOOGLE_CONSENT_URL = "https://accounts.google.com/o/oauth2/auth";
    private static final String LOGIN_CALLBACK_URL = "https://api.jinear.test/v1/oauth/google/callback/login";
    private static final String ATTACH_MAIL_CALLBACK_URL = "https://api.jinear.test/v1/oauth/google/callback/attach-mail";
    private static final String ATTACH_CALENDAR_CALLBACK_URL = "https://api.jinear.test/v1/oauth/google/callback/attach-calendar";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String CSRF = "it-csrf-value";
    private static final Duration STATE_COOKIE_MAX_AGE = Duration.ofMinutes(10);

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_login_add.sql")
    void should_retrieve_login_redirect_info_without_a_session() {
        EntityExchangeResult<AuthRedirectInfoResponse> result = restTestClient.get()
                .uri(LOGIN_URL)
                .exchange()
                .expectBody(AuthRedirectInfoResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String redirectUrl = result.getResponseBody().getRedirectUrl();
        assertThat(redirectUrl).startsWith(GOOGLE_CONSENT_URL);
        Map<String, String> parameters = parse(redirectUrl);
        assertThat(parameters.get("client_id")).isEqualTo("it");
        assertThat(parameters.get("redirect_uri")).isEqualTo(LOGIN_CALLBACK_URL);
        assertThat(parameters.get("response_type")).isEqualTo("code");
        assertThat(parameters.get("scope")).contains("openid").doesNotContain("calendar").doesNotContain("gmail");
        assertStateTokenMatchesStateCookie(parameters, result);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_login_add.sql")
    void should_give_each_login_redirect_info_a_new_state_token() {
        EntityExchangeResult<AuthRedirectInfoResponse> firstResult = retrieveLoginRedirectInfo();
        EntityExchangeResult<AuthRedirectInfoResponse> secondResult = retrieveLoginRedirectInfo();

        ResponseCookie firstStateCookie = firstResult.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE);
        ResponseCookie secondStateCookie = secondResult.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE);
        assertThat(firstStateCookie.getValue()).isNotEqualTo(secondStateCookie.getValue());
    }

    @Test
    void should_refuse_login_redirect_info_when_sign_in_with_google_is_disabled() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(LOGIN_URL)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE)).isNull();
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_login_add.sql")
    void should_retrieve_mobile_login_redirect_info_with_the_csrf_in_the_state() {
        RetrieveMobileLoginRedirectInfoRequest request = buildMobileRequest(CSRF);

        EntityExchangeResult<AuthRedirectInfoResponse> result = restTestClient.post()
                .uri(MOBILE_LOGIN_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(AuthRedirectInfoResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, String> parameters = parse(result.getResponseBody().getRedirectUrl());
        assertThat(parameters.get("redirect_uri")).isEqualTo(LOGIN_CALLBACK_URL);
        assertThat(parameters.get("state")).contains(CSRF);
        assertThat(result.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE)).isNull();
    }

    @Test
    void should_refuse_mobile_login_redirect_info_when_sign_in_with_google_is_disabled() {
        RetrieveMobileLoginRedirectInfoRequest request = buildMobileRequest(CSRF);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(MOBILE_LOGIN_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_login_add.sql")
    void should_refuse_mobile_login_redirect_info_without_a_csrf() {
        RetrieveMobileLoginRedirectInfoRequest request = buildMobileRequest(null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(MOBILE_LOGIN_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_calendar_flag_add.sql")
    void should_retrieve_calendar_attach_redirect_info_for_a_workspace_member() {
        EntityExchangeResult<AuthRedirectInfoResponse> result = retrieveAttachRedirectInfo(ATTACH_CALENDAR_URL, WORKSPACE_ID, MEMBER_ACCOUNT_ID, AuthRedirectInfoResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, String> parameters = parse(result.getResponseBody().getRedirectUrl());
        assertThat(parameters.get("redirect_uri")).isEqualTo(ATTACH_CALENDAR_CALLBACK_URL);
        assertThat(parameters.get("state")).contains(WORKSPACE_ID);
        assertThat(parameters.get("scope")).contains("calendar");
        assertStateTokenMatchesStateCookie(parameters, result);
    }

    @Test
    void should_refuse_calendar_attach_redirect_info_when_the_flag_is_disabled() {
        EntityExchangeResult<BaseResponse> result = retrieveAttachRedirectInfo(ATTACH_CALENDAR_URL, WORKSPACE_ID, MEMBER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_calendar_flag_add.sql")
    void should_refuse_calendar_attach_redirect_info_for_a_workspace_the_account_is_not_in() {
        EntityExchangeResult<BaseResponse> result = retrieveAttachRedirectInfo(ATTACH_CALENDAR_URL, OUTSIDER_WORKSPACE_ID, MEMBER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE)).isNull();
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/google_calendar_flag_add.sql")
    void should_refuse_calendar_attach_redirect_info_without_a_session() {
        EntityExchangeResult<String> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(ATTACH_CALENDAR_URL).queryParam("workspaceId", WORKSPACE_ID).build())
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody()).doesNotContain(GOOGLE_CONSENT_URL);
    }

    @Test
    void should_retrieve_mail_attach_redirect_info_for_a_workspace_member() {
        EntityExchangeResult<AuthRedirectInfoResponse> result = retrieveAttachRedirectInfo(ATTACH_MAIL_URL, WORKSPACE_ID, MEMBER_ACCOUNT_ID, AuthRedirectInfoResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, String> parameters = parse(result.getResponseBody().getRedirectUrl());
        assertThat(parameters.get("redirect_uri")).isEqualTo(ATTACH_MAIL_CALLBACK_URL);
        assertThat(parameters.get("state")).contains(WORKSPACE_ID);
        assertStateTokenMatchesStateCookie(parameters, result);
    }

    @Test
    void should_refuse_mail_attach_redirect_info_for_a_workspace_the_account_is_not_in() {
        EntityExchangeResult<BaseResponse> result = retrieveAttachRedirectInfo(ATTACH_MAIL_URL, OUTSIDER_WORKSPACE_ID, MEMBER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_refuse_mail_attach_redirect_info_without_a_session() {
        EntityExchangeResult<String> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(ATTACH_MAIL_URL).queryParam("workspaceId", WORKSPACE_ID).build())
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody()).doesNotContain(GOOGLE_CONSENT_URL);
    }

    @Test
    @Disabled("JIN-633")
    void should_refuse_mail_attach_redirect_info_with_an_oversized_workspace_id() {
        String oversizedWorkspaceId = "w".repeat(27);

        EntityExchangeResult<BaseResponse> result = retrieveAttachRedirectInfo(ATTACH_MAIL_URL, oversizedWorkspaceId, MEMBER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private EntityExchangeResult<AuthRedirectInfoResponse> retrieveLoginRedirectInfo() {
        return restTestClient.get()
                .uri(LOGIN_URL)
                .exchange()
                .expectBody(AuthRedirectInfoResponse.class)
                .returnResult();
    }

    private void assertStateTokenMatchesStateCookie(Map<String, String> parameters, EntityExchangeResult<AuthRedirectInfoResponse> result) {
        ResponseCookie stateCookie = result.getResponseCookies().getFirst(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE);
        assertThat(stateCookie).isNotNull();
        assertThat(stateCookie.isHttpOnly()).isTrue();
        assertThat(stateCookie.getPath()).isEqualTo("/");
        assertThat(stateCookie.getMaxAge()).isEqualTo(STATE_COOKIE_MAX_AGE);
        assertThat(stateCookie.getValue()).isNotBlank();
        assertThat(parameters.get("state")).contains("\"stateToken\":\"" + stateCookie.getValue() + "\"");
    }

    private <T> EntityExchangeResult<T> retrieveAttachRedirectInfo(String url, String workspaceId, String accountId, Class<T> responseType) {
        return restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(url).queryParam("workspaceId", workspaceId).build())
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }

    private RetrieveMobileLoginRedirectInfoRequest buildMobileRequest(String csrf) {
        RetrieveMobileLoginRedirectInfoRequest request = new RetrieveMobileLoginRedirectInfoRequest();
        request.setCsrf(csrf);
        return request;
    }

    private Map<String, String> parse(String redirectUrl) {
        MultiValueMap<String, String> queryParams = UriComponentsBuilder.fromUriString(redirectUrl).build().getQueryParams();
        Map<String, String> decoded = new HashMap<>();
        queryParams.forEach((name, values) -> {
            if (values.get(0) != null) {
                decoded.put(name, URLDecoder.decode(values.get(0), StandardCharsets.UTF_8));
            }
        });
        return decoded;
    }
}

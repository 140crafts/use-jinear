package co.jinear.core.controller.oauth.provider;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.oauth.OauthConsentInfoDto;
import co.jinear.core.model.request.oauth.OauthConsentRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.oauth.OauthConsentInfoResponse;
import co.jinear.core.model.response.oauth.OauthConsentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/oauth_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/oauth_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class OauthAuthorizeControllerIT extends BaseIT {

    private static final String CONSENT_INFO_URL = "/v1/oauth/authorize/info/{requestId}";
    private static final String CONSENT_URL = "/v1/oauth/authorize/consent";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String CLIENT_ID = "it-oauth-client-assistant";
    private static final String PENDING_REQUEST_ID = "it-oauth-request-pending";
    private static final String WITHOUT_OFFLINE_ACCESS_REQUEST_ID = "it-oauth-request-without-offline-access";
    private static final String DESKTOP_REQUEST_ID = "it-oauth-request-desktop";
    private static final String EXPIRED_REQUEST_ID = "it-oauth-request-expired";
    private static final String ANSWERED_REQUEST_ID = "it-oauth-request-answered";
    private static final String MEMBER_CONNECTION_ID = "it-oauth-connection-member";
    private static final String REQUEST_EXPIRED_ERROR_CODE = "705";
    private static final int SEEDED_CODE_COUNT = 1;
    private static final String CODE_COUNT_SQL = "SELECT COUNT(*) FROM oauth_authorization_code WHERE client_id = ? AND account_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_consent_info_without_a_session() {
        EntityExchangeResult<OauthConsentInfoResponse> result = retrieveConsentInfo(PENDING_REQUEST_ID, OauthConsentInfoResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        OauthConsentInfoDto info = result.getResponseBody().getOauthConsentInfoDto();
        assertThat(info.getRequestId()).isEqualTo(PENDING_REQUEST_ID);
        assertThat(info.getClientName()).isEqualTo("IT Assistant");
        assertThat(info.getClientDisplayHost()).isEqualTo(CLIENT_ID);
        assertThat(info.getClientUri()).isEqualTo("https://assistant.jinear.test");
        assertThat(info.getLogoUri()).isEqualTo("https://assistant.jinear.test/logo.png");
        assertThat(info.getPolicyUri()).isEqualTo("https://assistant.jinear.test/policy");
        assertThat(info.getTosUri()).isEqualTo("https://assistant.jinear.test/tos");
        assertThat(info.getRedirectHost()).isEqualTo("assistant.jinear.test");
        assertThat(info.getLoopbackOnly()).isFalse();
        assertThat(info.getRequestedScopes()).containsExactly("tasks:read", "tasks:write", "offline_access");
    }

    @Test
    void should_flag_a_loopback_only_client_in_the_consent_info() {
        EntityExchangeResult<OauthConsentInfoResponse> result = retrieveConsentInfo(DESKTOP_REQUEST_ID, OauthConsentInfoResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        OauthConsentInfoDto info = result.getResponseBody().getOauthConsentInfoDto();
        assertThat(info.getLoopbackOnly()).isTrue();
        assertThat(info.getRedirectHost()).isEqualTo("127.0.0.1");
        assertThat(info.getRequestedScopes()).containsExactly("notes:read", "notes:write");
    }

    @Test
    void should_refuse_consent_info_of_an_unknown_request() {
        EntityExchangeResult<String> result = retrieveConsentInfo("it-oauth-request-unknown", String.class);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_refuse_consent_info_of_an_expired_request() {
        EntityExchangeResult<String> result = retrieveConsentInfo(EXPIRED_REQUEST_ID, String.class);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_refuse_consent_info_of_an_already_answered_request() {
        EntityExchangeResult<String> result = retrieveConsentInfo(ANSWERED_REQUEST_ID, String.class);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_approve_consent_and_redirect_to_the_client_with_a_code_and_state() {
        EntityExchangeResult<OauthConsentResponse> result = submitConsent(PENDING_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        UriComponents redirect = UriComponentsBuilder.fromUriString(result.getResponseBody().getRedirectUrl()).build();
        assertThat(redirect.getScheme()).isEqualTo("https");
        assertThat(redirect.getHost()).isEqualTo("assistant.jinear.test");
        assertThat(redirect.getPath()).isEqualTo("/callback");
        assertThat(redirect.getQueryParams().getFirst("code")).contains(".");
        assertThat(redirect.getQueryParams().getFirst("state")).isEqualTo("it-state");
        assertThat(redirect.getQueryParams().getFirst("error")).isNull();
        Integer codeCount = jdbcTemplate.queryForObject(CODE_COUNT_SQL, Integer.class, CLIENT_ID, MEMBER_ACCOUNT_ID);
        assertThat(codeCount).isEqualTo(SEEDED_CODE_COUNT + 1);
    }

    @Test
    void should_persist_a_hashed_code_bound_to_the_request_on_approval() {
        EntityExchangeResult<OauthConsentResponse> result = submitConsent(PENDING_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        UriComponents redirect = UriComponentsBuilder.fromUriString(result.getResponseBody().getRedirectUrl()).build();
        String code = redirect.getQueryParams().getFirst("code");
        String codeId = code.substring(0, code.indexOf('.'));
        String secret = code.substring(code.indexOf('.') + 1);
        Map<String, Object> storedCode = jdbcTemplate.queryForMap(
                "SELECT hashed_code, account_id, client_id, oauth_connection_id, redirect_uri, scope, code_challenge, code_challenge_method, resource, consumed_at FROM oauth_authorization_code WHERE oauth_authorization_code_id = ?",
                codeId);
        assertThat(storedCode.get("hashed_code")).isNotEqualTo(secret);
        assertThat(storedCode)
                .containsEntry("account_id", MEMBER_ACCOUNT_ID)
                .containsEntry("client_id", CLIENT_ID)
                .containsEntry("oauth_connection_id", MEMBER_CONNECTION_ID)
                .containsEntry("redirect_uri", "https://assistant.jinear.test/callback")
                .containsEntry("scope", "tasks:read tasks:write offline_access")
                .containsEntry("code_challenge", "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")
                .containsEntry("code_challenge_method", "S256")
                .containsEntry("resource", "https://api.jinear.test/mcp")
                .containsEntry("consumed_at", null);
    }

    @Test
    void should_mark_the_request_as_answered_on_approval() {
        submitConsent(PENDING_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        Object completedAt = jdbcTemplate.queryForObject(
                "SELECT completed_at FROM oauth_authorization_request WHERE oauth_authorization_request_id = ?", Object.class, PENDING_REQUEST_ID);
        assertThat(completedAt).isNotNull();
    }

    @Test
    void should_create_a_connection_with_a_session_for_a_first_time_client() {
        submitConsent(PENDING_REQUEST_ID, Boolean.TRUE, OWNER_ACCOUNT_ID);

        Map<String, Object> connection = jdbcTemplate.queryForMap(
                "SELECT client_name, granted_scopes, session_info_id FROM oauth_connection WHERE account_id = ? AND client_id = ? AND passive_id IS NULL",
                OWNER_ACCOUNT_ID, CLIENT_ID);
        assertThat(connection)
                .containsEntry("client_name", "IT Assistant")
                .containsEntry("granted_scopes", "tasks:read tasks:write offline_access");
        assertThat(connection.get("session_info_id")).isNotNull();
    }

    @Test
    void should_reuse_the_existing_connection_and_replace_its_granted_scopes() {
        submitConsent(WITHOUT_OFFLINE_ACCESS_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        Integer connectionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM oauth_connection WHERE account_id = ? AND client_id = ? AND passive_id IS NULL", Integer.class, MEMBER_ACCOUNT_ID, CLIENT_ID);
        String grantedScopes = jdbcTemplate.queryForObject(
                "SELECT granted_scopes FROM oauth_connection WHERE oauth_connection_id = ?", String.class, MEMBER_CONNECTION_ID);
        assertThat(connectionCount).isEqualTo(1);
        assertThat(grantedScopes).isEqualTo("tasks:read");
    }

    @Test
    void should_deny_consent_and_redirect_to_the_client_with_access_denied() {
        EntityExchangeResult<OauthConsentResponse> result = submitConsent(PENDING_REQUEST_ID, Boolean.FALSE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        UriComponents redirect = UriComponentsBuilder.fromUriString(result.getResponseBody().getRedirectUrl()).build();
        assertThat(redirect.getHost()).isEqualTo("assistant.jinear.test");
        assertThat(redirect.getQueryParams().getFirst("error")).isEqualTo("access_denied");
        assertThat(redirect.getQueryParams().getFirst("state")).isEqualTo("it-state");
        assertThat(redirect.getQueryParams().getFirst("code")).isNull();
        Integer codeCount = jdbcTemplate.queryForObject(CODE_COUNT_SQL, Integer.class, CLIENT_ID, MEMBER_ACCOUNT_ID);
        assertThat(codeCount).isEqualTo(SEEDED_CODE_COUNT);
        Object completedAt = jdbcTemplate.queryForObject(
                "SELECT completed_at FROM oauth_authorization_request WHERE oauth_authorization_request_id = ?", Object.class, PENDING_REQUEST_ID);
        assertThat(completedAt).isNotNull();
    }

    @Test
    void should_leave_the_connection_untouched_when_consent_is_denied() {
        submitConsent(WITHOUT_OFFLINE_ACCESS_REQUEST_ID, Boolean.FALSE, MEMBER_ACCOUNT_ID);

        String grantedScopes = jdbcTemplate.queryForObject(
                "SELECT granted_scopes FROM oauth_connection WHERE oauth_connection_id = ?", String.class, MEMBER_CONNECTION_ID);
        assertThat(grantedScopes).isEqualTo("tasks:read tasks:write offline_access");
    }

    @Test
    void should_omit_state_from_the_redirect_when_the_client_sent_none() {
        EntityExchangeResult<OauthConsentResponse> result = submitConsent(DESKTOP_REQUEST_ID, Boolean.TRUE, OWNER_ACCOUNT_ID);

        UriComponents redirect = UriComponentsBuilder.fromUriString(result.getResponseBody().getRedirectUrl()).build();
        assertThat(redirect.getHost()).isEqualTo("127.0.0.1");
        assertThat(redirect.getPort()).isEqualTo(51763);
        assertThat(redirect.getQueryParams().getFirst("code")).isNotBlank();
        assertThat(redirect.getQueryParams().getFirst("state")).isNull();
    }

    @Test
    void should_refuse_answering_the_same_request_twice() {
        EntityExchangeResult<OauthConsentResponse> firstResult = submitConsent(PENDING_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> secondResult = submitConsentExpectingError(PENDING_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(secondResult.getStatus().is4xxClientError()).isTrue();
        Integer codeCount = jdbcTemplate.queryForObject(CODE_COUNT_SQL, Integer.class, CLIENT_ID, MEMBER_ACCOUNT_ID);
        assertThat(codeCount).isEqualTo(SEEDED_CODE_COUNT + 1);
    }

    @Test
    void should_refuse_consent_for_an_expired_request() {
        EntityExchangeResult<BaseResponse> result = submitConsentExpectingError(EXPIRED_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        Integer codeCount = jdbcTemplate.queryForObject(CODE_COUNT_SQL, Integer.class, CLIENT_ID, MEMBER_ACCOUNT_ID);
        assertThat(codeCount).isEqualTo(SEEDED_CODE_COUNT);
    }

    @Test
    void should_answer_a_refused_consent_with_the_jinear_error_envelope() {
        EntityExchangeResult<BaseResponse> result = submitConsentExpectingError(EXPIRED_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(REQUEST_EXPIRED_ERROR_CODE);
    }

    @Test
    void should_refuse_consent_for_an_already_answered_request() {
        EntityExchangeResult<BaseResponse> result = submitConsentExpectingError(ANSWERED_REQUEST_ID, Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        Integer codeCount = jdbcTemplate.queryForObject(CODE_COUNT_SQL, Integer.class, CLIENT_ID, MEMBER_ACCOUNT_ID);
        assertThat(codeCount).isEqualTo(SEEDED_CODE_COUNT);
    }

    @Test
    void should_refuse_consent_for_an_unknown_request() {
        EntityExchangeResult<BaseResponse> result = submitConsentExpectingError("it-oauth-request-unknown", Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_refuse_consent_without_a_session() {
        OauthConsentRequest request = buildConsentRequest(PENDING_REQUEST_ID, Boolean.TRUE);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(CONSENT_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        Integer codeCount = jdbcTemplate.queryForObject(CODE_COUNT_SQL, Integer.class, CLIENT_ID, MEMBER_ACCOUNT_ID);
        assertThat(codeCount).isEqualTo(SEEDED_CODE_COUNT);
    }

    @Test
    void should_refuse_consent_with_a_blank_request_id() {
        EntityExchangeResult<BaseResponse> result = submitConsentExpectingError(" ", Boolean.TRUE, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_consent_without_a_decision() {
        EntityExchangeResult<BaseResponse> result = submitConsentExpectingError(PENDING_REQUEST_ID, null, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private <T> EntityExchangeResult<T> retrieveConsentInfo(String requestId, Class<T> responseType) {
        return restTestClient.get()
                .uri(CONSENT_INFO_URL, requestId)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }

    private EntityExchangeResult<OauthConsentResponse> submitConsent(String requestId, Boolean approved, String accountId) {
        OauthConsentRequest request = buildConsentRequest(requestId, approved);
        return restTestClient.post()
                .uri(CONSENT_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(OauthConsentResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> submitConsentExpectingError(String requestId, Boolean approved, String accountId) {
        OauthConsentRequest request = buildConsentRequest(requestId, approved);
        return restTestClient.post()
                .uri(CONSENT_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private OauthConsentRequest buildConsentRequest(String requestId, Boolean approved) {
        OauthConsentRequest request = new OauthConsentRequest();
        request.setRequestId(requestId);
        request.setApproved(approved);
        return request;
    }
}

package co.jinear.core.controller.account;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.session.AccountSessionDto;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.request.account.CompleteResetPasswordRequest;
import co.jinear.core.model.request.account.UpdatePasswordRequest;
import co.jinear.core.model.request.management.AdminAccountPasswordUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.auth.AccountSessionListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/account_add.sql", "classpath:sql/admin_account_add.sql", "classpath:sql/oauth_add.sql", "classpath:sql/account_session_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/admin_account_revert.sql", "classpath:sql/account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AccountSessionControllerIT extends BaseIT {

    private static final String SESSION_URL = "/v1/account/session";
    private static final String ACCOUNT_URL = "/v1/account";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String ADMIN_ACCOUNT_ID = "it-account-admin";
    private static final String CURRENT_SESSION_ID = "session-of-it-account-member";
    private static final String PHONE_SESSION_ID = "it-session-member-phone";
    private static final String CONNECTION_SESSION_ID = "it-session-member-connection";
    private static final String OUTSIDER_SESSION_ID = "it-session-outsider-phone";
    private static final String CONNECTION_ID = "it-oauth-connection-member";
    private static final String CURRENT_SESSION_ERROR_CODE = "16009";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_active_browser_sessions_of_the_current_account() {
        HttpHeaders memberHeaders = buildMemberHeaders(MEMBER_ACCOUNT_ID);

        EntityExchangeResult<AccountSessionListingResponse> result = restTestClient.get()
                .uri(SESSION_URL + "/list")
                .headers(headers -> headers.addAll(memberHeaders))
                .exchange()
                .expectBody(AccountSessionListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<AccountSessionDto> sessions = result.getResponseBody().getAccountSessionDtoList();
        assertThat(sessions).extracting(AccountSessionDto::getSessionInfoId).containsExactly(CURRENT_SESSION_ID, PHONE_SESSION_ID);
        assertThat(sessions).extracting(AccountSessionDto::isCurrentSession).containsExactly(true, false);
        assertThat(sessions.getFirst().getLastActiveAt()).isNotNull();
        assertThat(sessions.getLast().getRemoteAddr()).isEqualTo("203.0.113.7");
        assertThat(sessions.getLast().getUserAgent()).isEqualTo("Mozilla/5.0 (iPhone)");
    }

    @Test
    void should_end_another_session_and_detach_its_notification_target() {
        EntityExchangeResult<BaseResponse> result = exchange(HttpMethod.DELETE, SESSION_URL + "/" + PHONE_SESSION_ID, buildMemberHeaders(MEMBER_ACCOUNT_ID), null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveEndReason(PHONE_SESSION_ID)).isEqualTo(SessionEndReason.ENDED_BY_USER.getValue());
        assertThat(retrieveEndReason(CURRENT_SESSION_ID)).isNull();
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM notification_target WHERE notification_target_id = 'it-target-member-phone'", String.class);
        assertThat(passiveId).isNotNull();
    }

    @Test
    void should_refuse_ending_the_current_session() {
        EntityExchangeResult<BaseResponse> result = exchange(HttpMethod.DELETE, SESSION_URL + "/" + CURRENT_SESSION_ID, buildMemberHeaders(MEMBER_ACCOUNT_ID), null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CURRENT_SESSION_ERROR_CODE);
        assertThat(retrieveEndReason(CURRENT_SESSION_ID)).isNull();
    }

    @Test
    void should_not_find_sessions_of_other_accounts_and_of_connections() {
        HttpHeaders memberHeaders = buildMemberHeaders(MEMBER_ACCOUNT_ID);

        HttpStatusCode outsiderStatus = exchange(HttpMethod.DELETE, SESSION_URL + "/" + OUTSIDER_SESSION_ID, memberHeaders, null).getStatus();
        HttpStatusCode connectionStatus = exchange(HttpMethod.DELETE, SESSION_URL + "/" + CONNECTION_SESSION_ID, memberHeaders, null).getStatus();

        assertThat(outsiderStatus).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(connectionStatus).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(retrieveEndReason(OUTSIDER_SESSION_ID)).isNull();
        assertThat(retrieveEndReason(CONNECTION_SESSION_ID)).isNull();
    }

    @Test
    void should_end_all_other_browser_sessions_and_keep_the_connection() {
        EntityExchangeResult<BaseResponse> result = exchange(HttpMethod.POST, SESSION_URL + "/end-others", buildMemberHeaders(MEMBER_ACCOUNT_ID), null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveEndReason(PHONE_SESSION_ID)).isEqualTo(SessionEndReason.ENDED_BY_USER.getValue());
        assertThat(retrieveEndReason(CURRENT_SESSION_ID)).isNull();
        assertThat(retrieveEndReason(CONNECTION_SESSION_ID)).isNull();
        assertThat(retrieveEndReason(OUTSIDER_SESSION_ID)).isNull();
    }

    @Test
    void should_refuse_requests_of_an_ended_session() {
        HttpHeaders memberHeaders = buildMemberHeaders(MEMBER_ACCOUNT_ID);
        HttpStatusCode statusBefore = exchange(HttpMethod.GET, ACCOUNT_URL, memberHeaders, null).getStatus();
        jdbcTemplate.update("UPDATE session_info SET ended_at = CURRENT_TIMESTAMP, end_reason = ? WHERE session_info_id = ?", SessionEndReason.ENDED_BY_USER.getValue(), CURRENT_SESSION_ID);

        HttpStatusCode statusAfter = exchange(HttpMethod.GET, ACCOUNT_URL, memberHeaders, null).getStatus();

        assertThat(statusBefore).isEqualTo(HttpStatus.OK);
        assertThat(statusAfter).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_a_copied_token_after_logout() {
        HttpHeaders memberHeaders = buildMemberHeaders(MEMBER_ACCOUNT_ID);

        HttpStatusCode logoutStatus = exchange(HttpMethod.POST, "/v1/auth/logout", memberHeaders, null).getStatus();
        HttpStatusCode statusAfter = exchange(HttpMethod.GET, ACCOUNT_URL, memberHeaders, null).getStatus();

        assertThat(logoutStatus).isEqualTo(HttpStatus.OK);
        assertThat(statusAfter).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(retrieveEndReason(CURRENT_SESSION_ID)).isEqualTo(SessionEndReason.LOGOUT.getValue());
        assertThat(retrieveEndReason(PHONE_SESSION_ID)).isNull();
    }

    @Test
    void should_refuse_admin_endpoints_after_the_admin_role_is_removed() {
        HttpHeaders adminHeaders = buildAdminHeaders(ADMIN_ACCOUNT_ID);
        HttpStatusCode statusBefore = exchange(HttpMethod.GET, "/v1/admin/account/list", adminHeaders, null).getStatus();
        jdbcTemplate.update("UPDATE account_role SET passive_id = 'it-passive' WHERE account_id = ?", ADMIN_ACCOUNT_ID);

        HttpStatusCode statusAfter = exchange(HttpMethod.GET, "/v1/admin/account/list", adminHeaders, null).getStatus();

        assertThat(statusBefore).isEqualTo(HttpStatus.OK);
        assertThat(statusAfter).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_end_other_browser_sessions_on_password_change_and_keep_the_connection() {
        UpdatePasswordRequest request = new UpdatePasswordRequest();
        request.setCurrentPassword("it-password");
        request.setNewPassword("new-it-password");

        EntityExchangeResult<BaseResponse> result = exchange(HttpMethod.POST, ACCOUNT_URL + "/password/update", buildMemberHeaders(MEMBER_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveEndReason(PHONE_SESSION_ID)).isEqualTo(SessionEndReason.PASSWORD_CHANGED.getValue());
        assertThat(retrieveEndReason(CURRENT_SESSION_ID)).isNull();
        assertThat(isConnectionRevoked()).isFalse();
    }

    @Test
    void should_end_all_sessions_and_connections_on_password_reset() {
        buildMemberHeaders(MEMBER_ACCOUNT_ID);
        insertResetPasswordToken();
        CompleteResetPasswordRequest request = new CompleteResetPasswordRequest();
        request.setUniqueToken("it-session-reset-token");

        EntityExchangeResult<BaseResponse> result = exchange(HttpMethod.POST, ACCOUNT_URL + "/password/reset/complete", buildGuestHeaders(), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertAllAccessEnded(SessionEndReason.PASSWORD_RESET);
    }

    @Test
    void should_end_all_sessions_and_connections_when_an_admin_sets_the_password() {
        buildMemberHeaders(MEMBER_ACCOUNT_ID);
        AdminAccountPasswordUpdateRequest request = new AdminAccountPasswordUpdateRequest();
        request.setNewPassword("brand-new-password");

        EntityExchangeResult<BaseResponse> result = exchange(HttpMethod.PUT, "/v1/admin/account/" + MEMBER_ACCOUNT_ID + "/password", buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertAllAccessEnded(SessionEndReason.PASSWORD_SET_BY_ADMIN);
        assertThat(retrieveEndReason(OUTSIDER_SESSION_ID)).isNull();
    }

    @Test
    void should_end_all_sessions_and_connections_when_the_account_is_deleted() {
        HttpHeaders memberHeaders = buildMemberHeaders(MEMBER_ACCOUNT_ID);

        HttpStatusCode deleteStatus = exchange(HttpMethod.DELETE, ACCOUNT_URL + "/delete", memberHeaders, null).getStatus();
        HttpStatusCode statusAfter = exchange(HttpMethod.GET, ACCOUNT_URL, memberHeaders, null).getStatus();

        assertThat(deleteStatus).isEqualTo(HttpStatus.OK);
        assertThat(statusAfter).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertAllAccessEnded(SessionEndReason.ACCOUNT_DELETED);
    }

    @Test
    void should_refuse_session_endpoints_without_session() {
        HttpHeaders guestHeaders = buildGuestHeaders();

        assertThat(exchange(HttpMethod.GET, SESSION_URL + "/list", guestHeaders, null).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange(HttpMethod.DELETE, SESSION_URL + "/" + PHONE_SESSION_ID, guestHeaders, null).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange(HttpMethod.POST, SESSION_URL + "/end-others", guestHeaders, null).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<BaseResponse> exchange(HttpMethod method, String uri, HttpHeaders requestHeaders, Object body) {
        RestTestClient.RequestBodySpec request = restTestClient.method(method)
                .uri(uri)
                .headers(headers -> headers.addAll(requestHeaders));
        if (Objects.nonNull(body)) {
            request.body(body);
        }
        return request.exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private void assertAllAccessEnded(SessionEndReason browserEndReason) {
        assertThat(retrieveEndReason(CURRENT_SESSION_ID)).isEqualTo(browserEndReason.getValue());
        assertThat(retrieveEndReason(PHONE_SESSION_ID)).isEqualTo(browserEndReason.getValue());
        assertThat(retrieveEndReason(CONNECTION_SESSION_ID)).isEqualTo(SessionEndReason.CONNECTION_REVOKED.getValue());
        assertThat(isConnectionRevoked()).isTrue();
        Integer activeRefreshTokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM oauth_refresh_token WHERE oauth_connection_id = ? AND passive_id IS NULL", Integer.class, CONNECTION_ID);
        assertThat(activeRefreshTokenCount).isZero();
    }

    private Integer retrieveEndReason(String sessionInfoId) {
        return jdbcTemplate.queryForObject("SELECT end_reason FROM session_info WHERE session_info_id = ?", Integer.class, sessionInfoId);
    }

    private boolean isConnectionRevoked() {
        return Objects.nonNull(jdbcTemplate.queryForObject("SELECT passive_id FROM oauth_connection WHERE oauth_connection_id = ?", String.class, CONNECTION_ID));
    }

    private void insertResetPasswordToken() {
        jdbcTemplate.update("INSERT INTO token (token_id, unique_token, common_token, related_object, token_type, expires_at, idate) VALUES ('it-session-reset', 'it-session-reset-token', 'it-session-reset-token', ?, ?, ?, CURRENT_TIMESTAMP)",
                MEMBER_ACCOUNT_ID, TokenType.RESET_PASSWORD.name(), System.currentTimeMillis() + 60_000);
    }
}

package co.jinear.core.controller.management;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.management.AdminAccountCreateRequest;
import co.jinear.core.model.request.management.AdminAccountEmailUpdateRequest;
import co.jinear.core.model.request.management.AdminAccountPasswordUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/admin_account_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/admin_account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AdminAccountControllerIT extends BaseIT {

    private static final String ACCOUNT_LIST_URL = "/v1/admin/account/list?page={page}";
    private static final String ACCOUNT_BASE_URL = "/v1/admin/account";
    private static final String ACCOUNT_PASSWORD_URL = "/v1/admin/account/{accountId}/password";
    private static final String ACCOUNT_EMAIL_URL = "/v1/admin/account/{accountId}/email";
    private static final String ACCOUNT_WORKSPACES_URL = "/v1/admin/account/{accountId}/workspaces";
    private static final String ACCOUNT_PROJECTS_URL = "/v1/admin/account/{accountId}/projects";
    private static final String ADMIN_ACCOUNT_ID = "it-account-admin";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String UNKNOWN_ACCOUNT_ID = "it-account-unknown";
    private static final String NEW_ACCOUNT_EMAIL = "created-by-admin@jinear.test";
    private static final String NEW_ACCOUNT_PASSWORD = "created-password";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String EMAIL_IN_USE_ERROR_CODE = "16001";
    private static final String EMAIL_IN_USE_BY_ANOTHER_ACCOUNT_ERROR_CODE = "16007";
    private static final String CONFIGURED_ADMIN_EMAIL_CHANGE_NOT_ALLOWED_ERROR_CODE = "16008";
    private static final String CONFIGURED_ADMIN_EMAIL = "admin@jinear.test";
    private static final String MEMBER_EMAIL = "member@jinear.test";
    private static final String OWNER_EMAIL = "owner@jinear.test";
    private static final String ACCOUNT_EMAIL_QUERY = "SELECT email FROM account WHERE account_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_all_accounts_for_admin() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(ACCOUNT_LIST_URL, 0)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        List<String> accountIds = page.path("content").valueStream()
                .map(account -> account.path("accountId").asString())
                .toList();
        assertThat(accountIds).containsExactlyInAnyOrder(ADMIN_ACCOUNT_ID, OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID, "it-account-outsider");
        assertThat(page.path("totalElements").asLong()).isEqualTo(4L);
    }

    @Test
    void should_list_empty_page_after_the_last_account_for_admin() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(ACCOUNT_LIST_URL, 5)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        assertThat(page.path("content").size()).isZero();
        assertThat(page.path("totalElements").asLong()).isEqualTo(4L);
    }

    @Test
    void should_refuse_account_listing_for_non_admin() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACCOUNT_LIST_URL, 0)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_account_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACCOUNT_LIST_URL, 0)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_create_confirmed_account_with_password_change_required_and_without_workspace_for_admin() {
        AdminAccountCreateRequest request = createRequest(NEW_ACCOUNT_EMAIL, NEW_ACCOUNT_PASSWORD);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        JsonNode account = result.getResponseBody().path("data");
        String createdAccountId = account.path("accountId").asString();
        assertThat(createdAccountId).isNotBlank();
        assertThat(account.path("email").asString()).isEqualTo(NEW_ACCOUNT_EMAIL);
        assertThat(account.path("emailConfirmed").asBoolean()).isTrue();
        Integer workspaceMemberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE account_id = ?", Integer.class, createdAccountId);
        Integer passwordCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account_password WHERE account_id = ?", Integer.class, createdAccountId);
        Integer userRoleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account_role WHERE account_id = ? AND role = 'USER'", Integer.class, createdAccountId);
        Boolean passwordAutoGenerated = jdbcTemplate.queryForObject("SELECT auto_generated FROM account_password WHERE account_id = ?", Boolean.class, createdAccountId);
        Boolean passwordChangeRequired = jdbcTemplate.queryForObject("SELECT change_required FROM account_password WHERE account_id = ?", Boolean.class, createdAccountId);
        assertThat(workspaceMemberCount).isZero();
        assertThat(passwordCount).isEqualTo(1);
        assertThat(userRoleCount).isEqualTo(1);
        assertThat(passwordAutoGenerated).isFalse();
        assertThat(passwordChangeRequired).isTrue();
    }

    @Test
    void should_refuse_account_creation_when_email_is_in_use() {
        AdminAccountCreateRequest request = createRequest("owner@jinear.test", NEW_ACCOUNT_PASSWORD);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EMAIL_IN_USE_ERROR_CODE);
    }

    @Test
    void should_refuse_account_creation_when_email_is_not_an_email() {
        AdminAccountCreateRequest request = createRequest("not-an-email", NEW_ACCOUNT_PASSWORD);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_account_creation_when_password_is_shorter_than_six_characters() {
        AdminAccountCreateRequest request = createRequest(NEW_ACCOUNT_EMAIL, "12345");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_account_creation_when_email_is_blank() {
        AdminAccountCreateRequest request = createRequest("", NEW_ACCOUNT_PASSWORD);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_account_creation_for_non_admin() {
        AdminAccountCreateRequest request = createRequest(NEW_ACCOUNT_EMAIL, NEW_ACCOUNT_PASSWORD);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer createdCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account WHERE email = ?", Integer.class, NEW_ACCOUNT_EMAIL);
        assertThat(createdCount).isZero();
    }

    @Test
    void should_refuse_account_creation_without_session() {
        AdminAccountCreateRequest request = createRequest(NEW_ACCOUNT_EMAIL, NEW_ACCOUNT_PASSWORD);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACCOUNT_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_password_and_mark_it_auto_generated_and_change_required_for_admin() {
        AdminAccountPasswordUpdateRequest request = passwordRequest("brand-new-password");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(ACCOUNT_PASSWORD_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<Boolean> autoGeneratedFlags = jdbcTemplate.queryForList("SELECT auto_generated FROM account_password WHERE account_id = ? AND passive_id IS NULL", Boolean.class, MEMBER_ACCOUNT_ID);
        List<Boolean> changeRequiredFlags = jdbcTemplate.queryForList("SELECT change_required FROM account_password WHERE account_id = ? AND passive_id IS NULL", Boolean.class, MEMBER_ACCOUNT_ID);
        List<String> activeHashes = jdbcTemplate.queryForList("SELECT password FROM account_password WHERE account_id = ? AND passive_id IS NULL", String.class, MEMBER_ACCOUNT_ID);
        assertThat(autoGeneratedFlags).containsExactly(Boolean.TRUE);
        assertThat(changeRequiredFlags).containsExactly(Boolean.TRUE);
        assertThat(activeHashes).hasSize(1);
        assertThat(activeHashes.getFirst()).isNotEqualTo("brand-new-password");
    }

    @Test
    void should_refuse_password_update_when_account_does_not_exist() {
        AdminAccountPasswordUpdateRequest request = passwordRequest("brand-new-password");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(ACCOUNT_PASSWORD_URL, UNKNOWN_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_password_update_when_password_is_too_short() {
        AdminAccountPasswordUpdateRequest request = passwordRequest("12345");

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(ACCOUNT_PASSWORD_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_password_update_when_password_is_missing() {
        AdminAccountPasswordUpdateRequest request = new AdminAccountPasswordUpdateRequest();

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(ACCOUNT_PASSWORD_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_password_update_for_non_admin() {
        AdminAccountPasswordUpdateRequest request = passwordRequest("brand-new-password");

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(ACCOUNT_PASSWORD_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        List<Boolean> autoGeneratedFlags = jdbcTemplate.queryForList("SELECT auto_generated FROM account_password WHERE account_id = ? AND passive_id IS NULL", Boolean.class, MEMBER_ACCOUNT_ID);
        assertThat(autoGeneratedFlags).containsExactly(Boolean.FALSE);
    }

    @Test
    void should_refuse_password_update_without_session() {
        AdminAccountPasswordUpdateRequest request = passwordRequest("brand-new-password");

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(ACCOUNT_PASSWORD_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_workspace_memberships_of_an_account_for_admin() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(ACCOUNT_WORKSPACES_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode memberships = result.getResponseBody().path("data");
        assertThat(memberships.size()).isEqualTo(1);
        assertThat(memberships.get(0).path("workspaceId").asString()).isEqualTo("it-workspace");
        assertThat(memberships.get(0).path("role").asString()).isEqualTo("MEMBER");
    }

    @Test
    void should_list_no_workspace_memberships_for_an_account_without_membership() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(ACCOUNT_WORKSPACES_URL, ADMIN_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("data").size()).isZero();
    }

    @Test
    void should_refuse_workspace_memberships_when_account_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(ACCOUNT_WORKSPACES_URL, UNKNOWN_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_memberships_for_non_admin() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACCOUNT_WORKSPACES_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_workspace_memberships_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACCOUNT_WORKSPACES_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_project_memberships_of_an_account_for_admin() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(ACCOUNT_PROJECTS_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode memberships = result.getResponseBody().path("data");
        assertThat(memberships.size()).isEqualTo(1);
        assertThat(memberships.get(0).path("projectId").asString()).isEqualTo("it-project");
        assertThat(memberships.get(0).path("accountId").asString()).isEqualTo(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_project_memberships_when_account_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(ACCOUNT_PROJECTS_URL, UNKNOWN_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_project_memberships_for_non_admin() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACCOUNT_PROJECTS_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_project_memberships_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACCOUNT_PROJECTS_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private AdminAccountCreateRequest createRequest(String email, String password) {
        AdminAccountCreateRequest request = new AdminAccountCreateRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private AdminAccountPasswordUpdateRequest passwordRequest(String newPassword) {
        AdminAccountPasswordUpdateRequest request = new AdminAccountPasswordUpdateRequest();
        request.setNewPassword(newPassword);
        return request;
    }

    @Test
    void should_store_email_in_lower_case_as_confirmed_for_admin_when_mail_is_not_configured() {
        EntityExchangeResult<BaseResponse> result = updateEmail(MEMBER_ACCOUNT_ID, "Renewed.Member@Jinear.TEST", ADMIN_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> member = jdbcTemplate.queryForMap("SELECT email, email_confirmed FROM account WHERE account_id = ?", MEMBER_ACCOUNT_ID);
        assertThat(member.get("email")).isEqualTo("renewed.member@jinear.test");
        assertThat(member.get("email_confirmed")).isEqualTo(Boolean.TRUE);
    }

    @Test
    void should_refuse_email_change_when_another_account_uses_the_email_in_other_letter_case() {
        EntityExchangeResult<BaseResponse> result = updateEmail(MEMBER_ACCOUNT_ID, "OWNER@jinear.test", ADMIN_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EMAIL_IN_USE_BY_ANOTHER_ACCOUNT_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject(ACCOUNT_EMAIL_QUERY, String.class, MEMBER_ACCOUNT_ID)).isEqualTo(MEMBER_EMAIL);
    }

    @Test
    void should_move_email_to_another_account_after_admin_gives_the_first_account_a_duplicate_marker() {
        EntityExchangeResult<BaseResponse> markResult = updateEmail(OWNER_ACCOUNT_ID, "owner@jinear.test+dup3", ADMIN_ACCOUNT_ID);
        EntityExchangeResult<BaseResponse> moveResult = updateEmail(MEMBER_ACCOUNT_ID, OWNER_EMAIL, ADMIN_ACCOUNT_ID);

        assertThat(markResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(moveResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(jdbcTemplate.queryForObject(ACCOUNT_EMAIL_QUERY, String.class, OWNER_ACCOUNT_ID)).isEqualTo("owner@jinear.test+dup3");
        assertThat(jdbcTemplate.queryForObject(ACCOUNT_EMAIL_QUERY, String.class, MEMBER_ACCOUNT_ID)).isEqualTo(OWNER_EMAIL);
    }

    @Test
    void should_invalidate_confirm_email_and_reset_password_tokens_when_admin_changes_email() {
        jdbcTemplate.update("INSERT INTO token (token_id, related_object, token_type, unique_token, common_token, expires_at, idate) VALUES ('it-token-admin-email-confirm', ?, 'CONFIRM_EMAIL', 'it-unique-admin-email-confirm', '111111', 4102444800000, CURRENT_TIMESTAMP)", MEMBER_ACCOUNT_ID);
        jdbcTemplate.update("INSERT INTO token (token_id, related_object, token_type, unique_token, common_token, expires_at, idate) VALUES ('it-token-admin-email-reset', ?, 'RESET_PASSWORD', 'it-unique-admin-email-reset', '222222', 4102444800000, CURRENT_TIMESTAMP)", MEMBER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = updateEmail(MEMBER_ACCOUNT_ID, "renewed.member@jinear.test", ADMIN_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer activeTokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM token WHERE token_id IN ('it-token-admin-email-confirm', 'it-token-admin-email-reset') AND passive_id IS NULL", Integer.class);
        assertThat(activeTokenCount).isZero();
    }

    @Test
    void should_refuse_email_change_of_configured_admin_account() {
        EntityExchangeResult<BaseResponse> result = updateEmail(ADMIN_ACCOUNT_ID, "renamed.admin@jinear.test", ADMIN_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CONFIGURED_ADMIN_EMAIL_CHANGE_NOT_ALLOWED_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject(ACCOUNT_EMAIL_QUERY, String.class, ADMIN_ACCOUNT_ID)).isEqualTo(CONFIGURED_ADMIN_EMAIL);
    }

    @Test
    void should_refuse_email_change_when_account_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = updateEmail(UNKNOWN_ACCOUNT_ID, "renewed.member@jinear.test", ADMIN_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_email_change_when_email_is_not_an_email() {
        AdminAccountEmailUpdateRequest request = emailRequest("not-an-email");

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(ACCOUNT_EMAIL_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildAdminHeaders(ADMIN_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbcTemplate.queryForObject(ACCOUNT_EMAIL_QUERY, String.class, MEMBER_ACCOUNT_ID)).isEqualTo(MEMBER_EMAIL);
    }

    @Test
    void should_refuse_email_change_for_non_admin() {
        AdminAccountEmailUpdateRequest request = emailRequest("renewed.member@jinear.test");

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(ACCOUNT_EMAIL_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        assertThat(jdbcTemplate.queryForObject(ACCOUNT_EMAIL_QUERY, String.class, MEMBER_ACCOUNT_ID)).isEqualTo(MEMBER_EMAIL);
    }

    private EntityExchangeResult<BaseResponse> updateEmail(String accountId, String email, String adminAccountId) {
        AdminAccountEmailUpdateRequest request = emailRequest(email);
        return restTestClient.put()
                .uri(ACCOUNT_EMAIL_URL, accountId)
                .headers(headers -> headers.addAll(buildAdminHeaders(adminAccountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private AdminAccountEmailUpdateRequest emailRequest(String email) {
        AdminAccountEmailUpdateRequest request = new AdminAccountEmailUpdateRequest();
        request.setEmail(email);
        return request;
    }
}

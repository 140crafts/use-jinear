package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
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

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_member_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/workspace_member_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class WorkspaceMemberControllerIT extends BaseIT {

    private static final String WORKSPACE_MEMBER_BASE_URL = "/v1/workspace/member";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OWNER_WORKSPACE_MEMBER_ID = "it-workspace-member-owner";
    private static final String MEMBER_WORKSPACE_MEMBER_ID = "it-workspace-member-member";
    private static final String OUTSIDER_WORKSPACE_MEMBER_ID = "it-workspace-member-outsider";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String UNKNOWN_ERROR_CODE = "99999";
    private static final String ACTIVE_MEMBERSHIP_ROLE_QUERY = "SELECT role FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL";
    private static final String ACTIVE_MEMBERSHIP_COUNT_QUERY = "SELECT COUNT(*) FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_workspace_members_with_account_details() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/list", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> accountIds = body.read("$.data.content[*].accountId");
        List<String> emails = body.read("$.data.content[*].account.email");
        List<String> roles = body.read("$.data.content[*].role");
        Integer totalElements = body.read("$.data.totalElements");
        assertThat(accountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(emails).containsExactlyInAnyOrder("owner@jinear.test", "member@jinear.test");
        assertThat(roles).containsExactlyInAnyOrder("OWNER", "MEMBER");
        assertThat(totalElements).isEqualTo(2);
    }

    @Test
    void should_refuse_workspace_member_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/list", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_member_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/list", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_kick_workspace_member_when_account_is_workspace_owner() {
        EntityExchangeResult<BaseResponse> kickResult = restTestClient.delete()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/kick/{workspaceMemberId}", WORKSPACE_ID, MEMBER_WORKSPACE_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<JsonNode> listingResult = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/list", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(kickResult.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = readJson(listingResult).read("$.data.content[*].accountId");
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_member WHERE workspace_member_id = ?", String.class, MEMBER_WORKSPACE_MEMBER_ID);
        assertThat(passiveId).isNotBlank();
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "WORKSPACE_MEMBER_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "MEMBER")
                .containsEntry("new_state", null);
    }

    @Test
    void should_refuse_kick_when_account_is_not_workspace_admin_or_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/kick/{workspaceMemberId}", WORKSPACE_ID, OWNER_WORKSPACE_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        Integer ownerMembershipCount = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, WORKSPACE_ID, OWNER_ACCOUNT_ID);
        assertThat(ownerMembershipCount).isEqualTo(1);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_return_not_found_when_kicked_membership_belongs_to_another_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/kick/{workspaceMemberId}", WORKSPACE_ID, OUTSIDER_WORKSPACE_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        Integer outsiderMembershipCount = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, OUTSIDER_WORKSPACE_ID, OUTSIDER_ACCOUNT_ID);
        assertThat(outsiderMembershipCount).isEqualTo(1);
    }

    @Test
    void should_join_workspace_as_member_when_workspace_join_type_is_public() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/join", OUTSIDER_WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String role = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_ROLE_QUERY, String.class, OUTSIDER_WORKSPACE_ID, MEMBER_ACCOUNT_ID);
        assertThat(role).isEqualTo("MEMBER");
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "WORKSPACE_MEMBER_JOINED");
        assertThat(activity)
                .containsEntry("workspace_id", OUTSIDER_WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_refuse_join_when_workspace_join_type_is_not_public() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/join", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer outsiderMembershipCount = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, WORKSPACE_ID, OUTSIDER_ACCOUNT_ID);
        assertThat(outsiderMembershipCount).isZero();
    }

    @Test
    void should_leave_workspace_by_workspace_username() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/leave", WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer memberMembershipCount = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, WORKSPACE_ID, MEMBER_ACCOUNT_ID);
        assertThat(memberMembershipCount).isZero();
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "WORKSPACE_MEMBER_LEFT");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", "MEMBER")
                .containsEntry("new_state", null);
    }

    @Test
    void should_refuse_leave_when_account_is_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/leave", WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        Integer ownerMembershipCount = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, WORKSPACE_ID, OWNER_ACCOUNT_ID);
        assertThat(ownerMembershipCount).isEqualTo(1);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_transfer_workspace_ownership_to_a_member() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/transfer-ownership/{toAccountId}", WORKSPACE_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String previousOwnerRole = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_ROLE_QUERY, String.class, WORKSPACE_ID, OWNER_ACCOUNT_ID);
        String newOwnerRole = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_ROLE_QUERY, String.class, WORKSPACE_ID, MEMBER_ACCOUNT_ID);
        assertThat(previousOwnerRole).isEqualTo("MEMBER");
        assertThat(newOwnerRole).isEqualTo("OWNER");
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "WORKSPACE_OWNERSHIP_TRANSFERRED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", OWNER_ACCOUNT_ID)
                .containsEntry("new_state", MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_ownership_transfer_when_account_is_not_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/transfer-ownership/{toAccountId}", WORKSPACE_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        String ownerRole = jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_ROLE_QUERY, String.class, WORKSPACE_ID, OWNER_ACCOUNT_ID);
        assertThat(ownerRole).isEqualTo("OWNER");
    }

    @Test
    void should_refuse_ownership_transfer_when_target_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_MEMBER_BASE_URL + "/{workspaceId}/transfer-ownership/{toAccountId}", WORKSPACE_ID, OUTSIDER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

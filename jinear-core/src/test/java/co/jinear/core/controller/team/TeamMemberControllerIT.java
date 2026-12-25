package co.jinear.core.controller.team;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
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

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/team_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/team_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TeamMemberControllerIT extends BaseIT {

    private static final String TEAM_MEMBER_BASE_URL = "/v1/team/member";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TEAM_ID = "it-team";
    private static final String PRIVATE_TEAM_ID = "it-team-private";
    private static final String OPEN_TEAM_ID = "it-team-open";
    private static final String ARCHIVED_TEAM_ID = "it-team-archived";
    private static final String OWNER_TEAM_MEMBER_ID = "it-team-member-owner";
    private static final String MEMBER_TEAM_MEMBER_ID = "it-team-member-member";
    private static final String UNKNOWN_ERROR_CODE = "99999";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String ACTIVE_MEMBERSHIP_QUERY = "SELECT project_member_id, workspace_id, role FROM project_member WHERE project_id = ? AND account_id = ? AND passive_id IS NULL";
    private static final String ACTIVE_MEMBERSHIP_COUNT_QUERY = "SELECT COUNT(*) FROM project_member WHERE project_id = ? AND account_id = ? AND passive_id IS NULL";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_add_team_member_when_account_is_workspace_owner() {
        AddTeamMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_TEAM_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> membership = jdbcTemplate.queryForMap(ACTIVE_MEMBERSHIP_QUERY, PRIVATE_TEAM_ID, MEMBER_ACCOUNT_ID);
        assertThat(membership.get("workspace_id")).isEqualTo(WORKSPACE_ID);
        assertThat(membership.get("role")).isEqualTo(ProjectMemberRoleType.MEMBER.getValue());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_ADDED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PRIVATE_TEAM_ID)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_refuse_adding_team_member_when_account_is_not_team_admin() {
        AddTeamMemberRequest request = buildAddRequest(OUTSIDER_ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countActiveMemberships(TEAM_ID, OUTSIDER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_adding_team_member_to_archived_team() {
        AddTeamMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, ARCHIVED_TEAM_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countActiveMemberships(ARCHIVED_TEAM_ID, MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_adding_team_member_when_role_is_missing() {
        AddTeamMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_TEAM_ID, null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_kick_team_member_when_account_is_team_admin() {
        EntityExchangeResult<BaseResponse> kickResult = restTestClient.delete()
                .uri(TEAM_MEMBER_BASE_URL + "/{teamMemberId}", MEMBER_TEAM_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<JsonNode> listingResult = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/list/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(kickResult.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM project_member WHERE project_member_id = ?", String.class, MEMBER_TEAM_MEMBER_ID);
        assertThat(passiveId).isNotNull();
        List<String> accountIds = readJson(listingResult).read("$.data.content[*].accountId");
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", TEAM_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "MEMBER")
                .containsEntry("new_state", null);
    }

    @Test
    void should_refuse_kicking_team_member_when_account_is_not_team_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TEAM_MEMBER_BASE_URL + "/{teamMemberId}", OWNER_TEAM_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countActiveMemberships(TEAM_ID, OWNER_ACCOUNT_ID)).isEqualTo(1);
    }

    @Test
    void should_join_on_demand_team_as_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL + "/join/{teamId}", OPEN_TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> membership = jdbcTemplate.queryForMap(ACTIVE_MEMBERSHIP_QUERY, OPEN_TEAM_ID, MEMBER_ACCOUNT_ID);
        assertThat(membership.get("role")).isEqualTo(ProjectMemberRoleType.MEMBER.getValue());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_JOINED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", OPEN_TEAM_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_refuse_joining_admin_managed_team_when_account_is_workspace_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL + "/join/{teamId}", PRIVATE_TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countActiveMemberships(PRIVATE_TEAM_ID, MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_joining_team_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL + "/join/{teamId}", OPEN_TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countActiveMemberships(OPEN_TEAM_ID, OUTSIDER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_leave_team() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TEAM_MEMBER_BASE_URL + "/leave/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(countActiveMemberships(TEAM_ID, MEMBER_ACCOUNT_ID)).isZero();
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_LEFT");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", TEAM_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", "MEMBER")
                .containsEntry("new_state", null);
    }

    @Test
    void should_return_not_found_when_leaving_team_account_is_not_member_of() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TEAM_MEMBER_BASE_URL + "/leave/{teamId}", PRIVATE_TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_list_team_members_with_account_details() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/list/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> accountIds = body.read("$.data.content[*].accountId");
        List<String> emails = body.read("$.data.content[*].account.email");
        List<String> roles = body.read("$.data.content[*].role");
        assertThat(accountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(emails).containsExactlyInAnyOrder("owner@jinear.test", "member@jinear.test");
        assertThat(roles).containsExactlyInAnyOrder(ProjectMemberRoleType.ADMIN.name(), ProjectMemberRoleType.MEMBER.name());
    }

    @Test
    void should_list_members_of_admin_managed_team_for_workspace_owner_outside_the_team() {
        AddTeamMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_TEAM_ID, ProjectMemberRoleType.ADMIN);
        restTestClient.post()
                .uri(TEAM_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus()
                .isOk();
        restTestClient.delete()
                .uri(TEAM_MEMBER_BASE_URL + "/{teamMemberId}", "it-team-member-owner-in-private")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectStatus()
                .isOk();

        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/list/{teamId}", PRIVATE_TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = readJson(result).read("$.data.content[*].accountId");
        assertThat(accountIds).containsExactly(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_team_member_listing_when_account_has_no_team_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/list/{teamId}", PRIVATE_TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_team_member_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/list/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_team_memberships_of_account_in_workspace() {
        EntityExchangeResult<TeamMembershipsResponse> result = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TeamMembershipsResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> teamIds = result.getResponseBody().getTeamMemberDtoList().stream()
                .map(TeamMemberDto::getTeamId)
                .toList();
        assertThat(teamIds).containsExactlyInAnyOrder(TEAM_ID, PRIVATE_TEAM_ID, OPEN_TEAM_ID, ARCHIVED_TEAM_ID);
    }

    @Test
    void should_refuse_team_memberships_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TEAM_MEMBER_BASE_URL + "/memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    private AddTeamMemberRequest buildAddRequest(String accountId, String teamId, ProjectMemberRoleType role) {
        AddTeamMemberRequest request = new AddTeamMemberRequest();
        request.setAccountId(accountId);
        request.setTeamId(teamId);
        request.setRole(role);
        return request;
    }

    private Integer countActiveMemberships(String teamId, String accountId) {
        return jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, teamId, accountId);
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

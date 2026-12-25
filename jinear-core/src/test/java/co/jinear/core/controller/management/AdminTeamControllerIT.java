package co.jinear.core.controller.management;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.management.AdminTeamMemberAddRequest;
import co.jinear.core.model.request.management.AdminTeamRenameRequest;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/admin_account_add.sql", "classpath:sql/admin_extra_member_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/admin_extra_member_revert.sql", "classpath:sql/admin_account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AdminTeamControllerIT extends BaseIT {

    private static final String TEAM_LIST_URL = "/v1/admin/team/list/{workspaceId}";
    private static final String TEAM_BASE_URL = "/v1/admin/team";
    private static final String TEAM_NAME_URL = "/v1/admin/team/{teamId}/name";
    private static final String TEAM_URL = "/v1/admin/team/{teamId}";
    private static final String TEAM_MEMBER_LIST_URL = "/v1/admin/team/{teamId}/member/list?page={page}";
    private static final String TEAM_MEMBER_URL = "/v1/admin/team/{teamId}/member";
    private static final String TEAM_MEMBER_REMOVE_URL = "/v1/admin/team/member/{teamMemberId}";
    private static final String ADMIN_ACCOUNT_ID = "it-account-admin";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String EXTRA_ACCOUNT_ID = "it-account-extra";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TEAM_ID = "it-team";
    private static final String TEAM_MEMBER_ID = "it-team-member-member";
    private static final String UNKNOWN_ID = "it-unknown";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String TEAM_NAME_IS_TAKEN_ERROR_CODE = "14002";
    private static final String ACCOUNT_ALREADY_TEAM_MEMBER_ERROR_CODE = "14010";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_teams_of_a_workspace_for_admin() {
        EntityExchangeResult<JsonNode> result = get(TEAM_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode teams = result.getResponseBody().path("data");
        assertThat(teams.size()).isEqualTo(1);
        assertThat(teams.get(0).path("teamId").asString()).isEqualTo(TEAM_ID);
        assertThat(teams.get(0).path("workspaceId").asString()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_refuse_team_listing_when_workspace_does_not_exist() {
        EntityExchangeResult<JsonNode> result = get(TEAM_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_team_listing_for_non_admin() {
        EntityExchangeResult<JsonNode> result = get(TEAM_LIST_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), WORKSPACE_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_team_listing_without_session() {
        EntityExchangeResult<JsonNode> result = get(TEAM_LIST_URL, buildGuestHeaders(), WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_initialize_team_with_default_workflow_statuses_for_admin() {
        TeamInitializeRequest request = initializeRequest(WORKSPACE_ID, "Platform", "platform", "plat");

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        JsonNode team = result.getResponseBody().path("data");
        String createdTeamId = team.path("teamId").asString();
        assertThat(createdTeamId).isNotBlank();
        assertThat(team.path("name").asString()).isEqualTo("Platform");
        assertThat(team.path("tag").asString()).isEqualTo("plat");
        assertThat(team.path("workspaceId").asString()).isEqualTo(WORKSPACE_ID);
        Integer statusCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_workflow_status WHERE project_id = ?", Integer.class, createdTeamId);
        assertThat(statusCount).isEqualTo(5);
        EntityExchangeResult<JsonNode> listResult = get(TEAM_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID);
        List<String> teamIds = listResult.getResponseBody().path("data").valueStream()
                .map(listed -> listed.path("teamId").asString())
                .toList();
        assertThat(teamIds).containsExactlyInAnyOrder(TEAM_ID, createdTeamId);
    }

    @Test
    void should_refuse_team_initialization_when_workspace_does_not_exist() {
        TeamInitializeRequest request = initializeRequest(UNKNOWN_ID, "Platform", "platform", "plat");

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_team_initialization_when_name_is_taken_in_workspace() {
        TeamInitializeRequest request = initializeRequest(WORKSPACE_ID, "Jinear IT", "platform", "plat");

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(TEAM_NAME_IS_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_team_initialization_when_name_is_blank() {
        TeamInitializeRequest request = initializeRequest(WORKSPACE_ID, "", "platform", "plat");

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_team_initialization_when_tag_is_missing() {
        TeamInitializeRequest request = initializeRequest(WORKSPACE_ID, "Platform", "platform", null);

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_team_initialization_for_non_admin() {
        TeamInitializeRequest request = initializeRequest(WORKSPACE_ID, "Platform", "platform", "plat");

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer teamCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project WHERE workspace_id = ?", Integer.class, WORKSPACE_ID);
        assertThat(teamCount).isEqualTo(1);
    }

    @Test
    void should_refuse_team_initialization_without_session() {
        TeamInitializeRequest request = initializeRequest(WORKSPACE_ID, "Platform", "platform", "plat");

        EntityExchangeResult<JsonNode> result = post(TEAM_BASE_URL, buildGuestHeaders(), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_rename_team_for_admin() {
        AdminTeamRenameRequest request = renameRequest("Renamed By Admin");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String name = jdbcTemplate.queryForObject("SELECT name FROM project WHERE project_id = ?", String.class, TEAM_ID);
        assertThat(name).isEqualTo("Renamed By Admin");
    }

    @Test
    void should_accept_rename_to_the_same_name_without_change() {
        AdminTeamRenameRequest request = renameRequest("Jinear IT");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String name = jdbcTemplate.queryForObject("SELECT name FROM project WHERE project_id = ?", String.class, TEAM_ID);
        assertThat(name).isEqualTo("Jinear IT");
    }

    @Test
    void should_refuse_team_rename_when_name_is_taken_by_another_team_of_the_workspace() {
        TeamInitializeRequest initializeRequest = initializeRequest(WORKSPACE_ID, "Platform", "platform", "plat");
        EntityExchangeResult<JsonNode> initializeResult = post(TEAM_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), initializeRequest);
        String createdTeamId = initializeResult.getResponseBody().path("data").path("teamId").asString();
        AdminTeamRenameRequest request = renameRequest("Jinear IT");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, createdTeamId);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(TEAM_NAME_IS_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_team_rename_when_team_does_not_exist() {
        AdminTeamRenameRequest request = renameRequest("Renamed By Admin");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_team_rename_when_name_is_blank() {
        AdminTeamRenameRequest request = renameRequest(" ");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_team_rename_when_name_is_longer_than_255_characters() {
        AdminTeamRenameRequest request = renameRequest("a".repeat(256));

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_team_rename_for_non_admin() {
        AdminTeamRenameRequest request = renameRequest("Renamed By Owner");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String name = jdbcTemplate.queryForObject("SELECT name FROM project WHERE project_id = ?", String.class, TEAM_ID);
        assertThat(name).isEqualTo("Jinear IT");
    }

    @Test
    void should_refuse_team_rename_without_session() {
        AdminTeamRenameRequest request = renameRequest("Renamed Without Session");

        EntityExchangeResult<JsonNode> result = put(TEAM_NAME_URL, buildGuestHeaders(), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_delete_team_and_its_memberships_for_admin() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String teamPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM project WHERE project_id = ?", String.class, TEAM_ID);
        Integer activeMemberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_member WHERE project_id = ? AND passive_id IS NULL", Integer.class, TEAM_ID);
        assertThat(teamPassiveId).isNotNull();
        assertThat(activeMemberCount).isZero();
        EntityExchangeResult<JsonNode> listResult = get(TEAM_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID);
        assertThat(listResult.getResponseBody().path("data").size()).isZero();
    }

    @Test
    void should_refuse_team_deletion_when_team_does_not_exist() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_team_deletion_for_non_admin() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), TEAM_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String teamPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM project WHERE project_id = ?", String.class, TEAM_ID);
        assertThat(teamPassiveId).isNull();
    }

    @Test
    void should_refuse_team_deletion_without_session() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_URL, buildGuestHeaders(), TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_team_members_for_admin() {
        EntityExchangeResult<JsonNode> result = get(TEAM_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), TEAM_ID, 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        List<String> accountIds = page.path("content").valueStream()
                .map(member -> member.path("accountId").asString())
                .toList();
        assertThat(accountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(page.path("totalElements").asLong()).isEqualTo(2L);
    }

    @Test
    void should_refuse_team_member_listing_when_team_does_not_exist() {
        EntityExchangeResult<JsonNode> result = get(TEAM_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), UNKNOWN_ID, 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_team_member_listing_for_non_admin() {
        EntityExchangeResult<JsonNode> result = get(TEAM_MEMBER_LIST_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), TEAM_ID, 0);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_team_member_listing_without_session() {
        EntityExchangeResult<JsonNode> result = get(TEAM_MEMBER_LIST_URL, buildGuestHeaders(), TEAM_ID, 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_add_workspace_member_to_team_for_admin() {
        AdminTeamMemberAddRequest request = memberAddRequest(EXTRA_ACCOUNT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        EntityExchangeResult<JsonNode> listResult = get(TEAM_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), TEAM_ID, 0);
        List<String> accountIds = listResult.getResponseBody().path("data").path("content").valueStream()
                .map(member -> member.path("accountId").asString())
                .toList();
        assertThat(accountIds).contains(EXTRA_ACCOUNT_ID);
        Integer role = jdbcTemplate.queryForObject("SELECT role FROM project_member WHERE project_id = ? AND account_id = ? AND passive_id IS NULL", Integer.class, TEAM_ID, EXTRA_ACCOUNT_ID);
        assertThat(role).isEqualTo(1);
    }

    @Test
    void should_refuse_adding_an_account_that_is_already_a_team_member() {
        AdminTeamMemberAddRequest request = memberAddRequest(MEMBER_ACCOUNT_ID, ProjectMemberRoleType.ADMIN);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(ACCOUNT_ALREADY_TEAM_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_an_account_that_is_not_a_workspace_member() {
        AdminTeamMemberAddRequest request = memberAddRequest(OUTSIDER_ACCOUNT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_an_account_that_does_not_exist() {
        AdminTeamMemberAddRequest request = memberAddRequest(UNKNOWN_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_a_member_to_a_team_that_does_not_exist() {
        AdminTeamMemberAddRequest request = memberAddRequest(EXTRA_ACCOUNT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_a_member_when_role_is_missing() {
        AdminTeamMemberAddRequest request = memberAddRequest(EXTRA_ACCOUNT_ID, null);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_adding_a_member_when_account_id_is_blank() {
        AdminTeamMemberAddRequest request = memberAddRequest("", ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_adding_a_member_for_non_admin() {
        AdminTeamMemberAddRequest request = memberAddRequest(EXTRA_ACCOUNT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), request, TEAM_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer memberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_member WHERE project_id = ? AND account_id = ?", Integer.class, TEAM_ID, EXTRA_ACCOUNT_ID);
        assertThat(memberCount).isZero();
    }

    @Test
    void should_refuse_adding_a_member_without_session() {
        AdminTeamMemberAddRequest request = memberAddRequest(EXTRA_ACCOUNT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(TEAM_MEMBER_URL, buildGuestHeaders(), request, TEAM_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_remove_team_member_for_admin() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), TEAM_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM project_member WHERE project_member_id = ?", String.class, TEAM_MEMBER_ID);
        assertThat(passiveId).isNotNull();
        EntityExchangeResult<JsonNode> listResult = get(TEAM_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), TEAM_ID, 0);
        List<String> accountIds = listResult.getResponseBody().path("data").path("content").valueStream()
                .map(member -> member.path("accountId").asString())
                .toList();
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_removing_a_team_member_that_does_not_exist() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_removing_a_team_member_for_non_admin() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_MEMBER_REMOVE_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), TEAM_MEMBER_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM project_member WHERE project_member_id = ?", String.class, TEAM_MEMBER_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_removing_a_team_member_without_session() {
        EntityExchangeResult<JsonNode> result = delete(TEAM_MEMBER_REMOVE_URL, buildGuestHeaders(), TEAM_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> get(String uri, HttpHeaders requestHeaders, Object... uriVariables) {
        return restTestClient.get()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> post(String uri, HttpHeaders requestHeaders, Object body, Object... uriVariables) {
        return restTestClient.post()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> put(String uri, HttpHeaders requestHeaders, Object body, Object... uriVariables) {
        return restTestClient.put()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> delete(String uri, HttpHeaders requestHeaders, Object... uriVariables) {
        return restTestClient.delete()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private TeamInitializeRequest initializeRequest(String workspaceId, String name, String username, String tag) {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(workspaceId);
        request.setName(name);
        request.setUsername(username);
        request.setTag(tag);
        return request;
    }

    private AdminTeamRenameRequest renameRequest(String name) {
        AdminTeamRenameRequest request = new AdminTeamRenameRequest();
        request.setName(name);
        return request;
    }

    private AdminTeamMemberAddRequest memberAddRequest(String accountId, ProjectMemberRoleType role) {
        AdminTeamMemberAddRequest request = new AdminTeamMemberAddRequest();
        request.setAccountId(accountId);
        request.setRole(role);
        return request;
    }
}

package co.jinear.core.controller.team;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.request.team.TeamNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/team_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/team_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TeamControllerIT extends BaseIT {

    private static final String TEAM_BASE_URL = "/v1/team";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TEAM_ID = "it-team";
    private static final String PRIVATE_TEAM_ID = "it-team-private";
    private static final String OPEN_TEAM_ID = "it-team-open";
    private static final String ARCHIVED_TEAM_ID = "it-team-archived";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OUTSIDER_TEAM_ID = "it-team-outsider";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String TEAM_NAME_TAKEN_ERROR_CODE = "14002";
    private static final String TEAM_TAG_TAKEN_ERROR_CODE = "14003";
    private static final String TEAM_USERNAME_TAKEN_ERROR_CODE = "14004";
    private static final String EXCEEDS_TIER_LIMITS_ERROR_CODE = "14100";
    private static final String TEAM_QUERY = "SELECT project_id, initialized_by, task_visibility, project_state, join_method FROM project WHERE workspace_id = ? AND name = ?";
    private static final String TEAM_COUNT_QUERY = "SELECT COUNT(*) FROM project WHERE workspace_id = ?";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_team_with_creator_as_admin_and_default_workflow() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Design Ops", "Design Ops", "DSG");

        EntityExchangeResult<TeamResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TeamResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TeamDto teamDto = result.getResponseBody().getTeamDto();
        assertThat(teamDto.getName()).isEqualTo("Design Ops");
        assertThat(teamDto.getTag()).isEqualTo("dsg");
        assertThat(teamDto.getUsername()).isEqualTo("design-ops");
        assertThat(teamDto.getJoinMethod()).isEqualTo(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        assertThat(teamDto.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        assertThat(teamDto.getTeamState()).isEqualTo(ProjectStateType.ACTIVE);
        String teamId = teamDto.getTeamId();
        Map<String, Object> storedTeam = jdbcTemplate.queryForMap(TEAM_QUERY, WORKSPACE_ID, "Design Ops");
        assertThat(storedTeam.get("project_id")).isEqualTo(teamId);
        assertThat(storedTeam.get("initialized_by")).isEqualTo(MEMBER_ACCOUNT_ID);
        List<Map<String, Object>> teamMembers = jdbcTemplate.queryForList("SELECT account_id, role FROM project_member WHERE project_id = ? AND passive_id IS NULL", teamId);
        assertThat(teamMembers).hasSize(1);
        assertThat(teamMembers.getFirst().get("account_id")).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(teamMembers.getFirst().get("role")).isEqualTo(0);
        List<String> workflowStateGroups = jdbcTemplate.queryForList("SELECT workflow_state_group FROM project_workflow_status WHERE project_id = ? AND passive_id IS NULL", String.class, teamId);
        assertThat(workflowStateGroups).containsExactlyInAnyOrder("BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED");
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, teamId, "PROJECT_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", teamId)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "Design Ops");
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(1);
    }

    @Test
    void should_initialize_team_that_syncs_members_with_workspace() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Everyone", "everyone", "EVR");
        request.setJoinMethod(ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);

        EntityExchangeResult<TeamResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TeamResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String teamId = result.getResponseBody().getTeamDto().getTeamId();
        List<String> teamMemberAccountIds = jdbcTemplate.queryForList("SELECT account_id FROM project_member WHERE project_id = ? AND passive_id IS NULL", String.class, teamId);
        assertThat(teamMemberAccountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<Map<String, Object>> activities = jdbcTemplate.queryForList("SELECT activity_type, performed_by, related_object_id FROM workspace_activity WHERE project_id = ? AND activity_type = 'MEMBER_JOIN'", teamId);
            assertThat(activities).hasSize(1);
            assertThat(activities.getFirst().get("activity_type")).isEqualTo("MEMBER_JOIN");
            assertThat(activities.getFirst().get("performed_by")).isEqualTo(OWNER_ACCOUNT_ID);
            assertThat(activities.getFirst().get("related_object_id")).isEqualTo(MEMBER_ACCOUNT_ID);
        });
    }

    @Test
    void should_initialize_team_with_restricted_task_visibility_on_pro_workspace() {
        TeamInitializeRequest request = buildInitializeRequest(OUTSIDER_WORKSPACE_ID, "Secret", "secret", "SCR");
        request.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        EntityExchangeResult<TeamResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TeamResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getTeamDto().getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        Map<String, Object> storedTeam = jdbcTemplate.queryForMap(TEAM_QUERY, OUTSIDER_WORKSPACE_ID, "Secret");
        assertThat(storedTeam.get("task_visibility")).isEqualTo(1);
    }

    @Test
    void should_refuse_restricted_task_visibility_on_basic_workspace() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Secret", "secret", "SCR");
        request.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EXCEEDS_TIER_LIMITS_ERROR_CODE);
        assertThat(countTeams(WORKSPACE_ID)).isEqualTo(4);
    }

    @Test
    void should_refuse_team_initialization_when_name_is_taken() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Jinear IT", "fresh", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TEAM_NAME_TAKEN_ERROR_CODE);
        assertThat(countTeams(WORKSPACE_ID)).isEqualTo(4);
    }

    @Test
    void should_refuse_team_initialization_when_tag_is_taken() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "fresh", "JIT");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TEAM_TAG_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_team_initialization_when_username_is_taken() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "PIT", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TEAM_USERNAME_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_team_initialization_when_account_is_not_in_workspace() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "fresh", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countTeams(WORKSPACE_ID)).isEqualTo(4);
    }

    @Test
    void should_refuse_team_initialization_when_name_is_blank() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, " ", "fresh", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_team_initialization_without_session() {
        TeamInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "fresh", "FRS");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_every_team_of_workspace_for_workspace_owner() {
        EntityExchangeResult<TeamListingResponse> result = restTestClient.get()
                .uri(TEAM_BASE_URL + "/from-workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TeamListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> teamIds = result.getResponseBody().getTeamDtoList().stream()
                .map(TeamDto::getTeamId)
                .toList();
        assertThat(teamIds).containsExactly(TEAM_ID, PRIVATE_TEAM_ID, OPEN_TEAM_ID, ARCHIVED_TEAM_ID);
    }

    @Test
    void should_list_only_own_teams_for_workspace_member() {
        EntityExchangeResult<TeamListingResponse> result = restTestClient.get()
                .uri(TEAM_BASE_URL + "/from-workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TeamListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> teamIds = result.getResponseBody().getTeamDtoList().stream()
                .map(TeamDto::getTeamId)
                .toList();
        assertThat(teamIds).containsExactly(TEAM_ID);
    }

    @Test
    void should_refuse_team_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TEAM_BASE_URL + "/from-workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_update_task_visibility_of_team_on_pro_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/task-visibility-type/{taskVisibilityType}", OUTSIDER_TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer taskVisibility = jdbcTemplate.queryForObject("SELECT task_visibility FROM project WHERE project_id = ?", Integer.class, OUTSIDER_TEAM_ID);
        assertThat(taskVisibility).isEqualTo(1);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, OUTSIDER_TEAM_ID, "PROJECT_TASK_VISIBILITY_TYPE_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", OUTSIDER_WORKSPACE_ID)
                .containsEntry("project_id", OUTSIDER_TEAM_ID)
                .containsEntry("performed_by", OUTSIDER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OUTSIDER_ACCOUNT_ID)
                .containsEntry("old_state", "VISIBLE_TO_ALL_PROJECT_MEMBERS")
                .containsEntry("new_state", "OWNER_ASSIGNEE_AND_ADMINS");
    }

    @Test
    void should_accept_and_return_previous_names_of_values_in_json() {
        String body = """
                {"workspaceId": "it-workspace", "name": "Design Ops", "username": "Design Ops", "tag": "DSG",
                 "joinMethod": "FROM_TEAM_ADMIN", "taskVisibility": "VISIBLE_TO_ALL_TEAM_MEMBERS"}
                """;

        EntityExchangeResult<String> result = restTestClient.post()
                .uri(TEAM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody())
                .contains("\"joinMethod\":\"FROM_TEAM_ADMIN\"")
                .contains("\"taskVisibility\":\"VISIBLE_TO_ALL_TEAM_MEMBERS\"");
        Map<String, Object> storedTeam = jdbcTemplate.queryForMap(TEAM_QUERY, WORKSPACE_ID, "Design Ops");
        assertThat(storedTeam).containsEntry("join_method", "FROM_PROJECT_ADMIN");
    }

    @Test
    void should_accept_previous_name_of_task_visibility_in_path() {
        jdbcTemplate.update("UPDATE project SET task_visibility = 1 WHERE project_id = ?", OUTSIDER_TEAM_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/task-visibility-type/{taskVisibilityType}", OUTSIDER_TEAM_ID, "VISIBLE_TO_ALL_TEAM_MEMBERS")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer taskVisibility = jdbcTemplate.queryForObject("SELECT task_visibility FROM project WHERE project_id = ?", Integer.class, OUTSIDER_TEAM_ID);
        assertThat(taskVisibility).isZero();
    }

    @Test
    void should_refuse_task_visibility_update_on_basic_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/task-visibility-type/{taskVisibilityType}", TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EXCEEDS_TIER_LIMITS_ERROR_CODE);
        Integer taskVisibility = jdbcTemplate.queryForObject("SELECT task_visibility FROM project WHERE project_id = ?", Integer.class, TEAM_ID);
        assertThat(taskVisibility).isZero();
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_task_visibility_update_when_account_is_not_team_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/task-visibility-type/{taskVisibilityType}", TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_archive_team_when_account_is_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/team-state/{teamState}", PRIVATE_TEAM_ID, ProjectStateType.ARCHIVED)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer teamState = jdbcTemplate.queryForObject("SELECT project_state FROM project WHERE project_id = ?", Integer.class, PRIVATE_TEAM_ID);
        assertThat(teamState).isEqualTo(ProjectStateType.ARCHIVED.getValue());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PRIVATE_TEAM_ID, "PROJECT_STATE_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PRIVATE_TEAM_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "ACTIVE")
                .containsEntry("new_state", "ARCHIVED");
    }

    @Test
    void should_not_write_activity_when_team_state_is_already_the_requested_state() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/team-state/{teamState}", ARCHIVED_TEAM_ID, ProjectStateType.ARCHIVED)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_team_state_update_when_account_is_not_team_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/team-state/{teamState}", TEAM_ID, ProjectStateType.ARCHIVED)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer teamState = jdbcTemplate.queryForObject("SELECT project_state FROM project WHERE project_id = ?", Integer.class, TEAM_ID);
        assertThat(teamState).isEqualTo(ProjectStateType.ACTIVE.getValue());
    }

    @Test
    void should_rename_team_when_account_is_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = updateProjectName(OWNER_ACCOUNT_ID, TEAM_ID, "Renamed IT");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveTeamName(TEAM_ID)).isEqualTo("Renamed IT");
    }

    @Test
    void should_refuse_team_rename_when_name_is_taken() {
        String nameOfAnotherTeam = retrieveTeamName(PRIVATE_TEAM_ID);
        String currentName = retrieveTeamName(TEAM_ID);

        EntityExchangeResult<BaseResponse> result = updateProjectName(OWNER_ACCOUNT_ID, TEAM_ID, nameOfAnotherTeam);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TEAM_NAME_TAKEN_ERROR_CODE);
        assertThat(retrieveTeamName(TEAM_ID)).isEqualTo(currentName);
    }

    @Test
    void should_refuse_team_rename_when_account_is_not_team_admin() {
        String currentName = retrieveTeamName(TEAM_ID);

        EntityExchangeResult<BaseResponse> result = updateProjectName(MEMBER_ACCOUNT_ID, TEAM_ID, "Renamed IT");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(retrieveTeamName(TEAM_ID)).isEqualTo(currentName);
    }

    @Test
    void should_refuse_team_rename_when_name_is_blank() {
        String currentName = retrieveTeamName(TEAM_ID);

        EntityExchangeResult<BaseResponse> result = updateProjectName(OWNER_ACCOUNT_ID, TEAM_ID, " ");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(retrieveTeamName(TEAM_ID)).isEqualTo(currentName);
    }

    private EntityExchangeResult<BaseResponse> updateProjectName(String accountId, String teamId, String name) {
        TeamNameUpdateRequest request = new TeamNameUpdateRequest();
        request.setName(name);
        return restTestClient.put()
                .uri(TEAM_BASE_URL + "/{teamId}/name", teamId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private String retrieveTeamName(String teamId) {
        return jdbcTemplate.queryForObject("SELECT name FROM project WHERE project_id = ?", String.class, teamId);
    }

    private TeamInitializeRequest buildInitializeRequest(String workspaceId, String name, String username, String tag) {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(workspaceId);
        request.setName(name);
        request.setUsername(username);
        request.setTag(tag);
        return request;
    }

    private Integer countTeams(String workspaceId) {
        return jdbcTemplate.queryForObject(TEAM_COUNT_QUERY, Integer.class, workspaceId);
    }
}

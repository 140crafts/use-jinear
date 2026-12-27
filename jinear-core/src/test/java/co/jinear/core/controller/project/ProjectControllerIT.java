package co.jinear.core.controller.project;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.project.ProjectIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.request.project.ProjectNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectResponse;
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

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/project_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/project_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class ProjectControllerIT extends BaseIT {

    private static final String PROJECT_BASE_URL = "/v1/project";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String PRIVATE_PROJECT_ID = "it-project-private";
    private static final String OPEN_PROJECT_ID = "it-project-open";
    private static final String ARCHIVED_PROJECT_ID = "it-project-archived";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OUTSIDER_PROJECT_ID = "it-project-outsider";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String PROJECT_NAME_TAKEN_ERROR_CODE = "14002";
    private static final String PROJECT_TAG_TAKEN_ERROR_CODE = "14003";
    private static final String PROJECT_USERNAME_TAKEN_ERROR_CODE = "14004";
    private static final String EXCEEDS_TIER_LIMITS_ERROR_CODE = "14100";
    private static final String PROJECT_QUERY = "SELECT project_id, initialized_by, task_visibility, project_state, join_method FROM project WHERE workspace_id = ? AND name = ?";
    private static final String PROJECT_COUNT_QUERY = "SELECT COUNT(*) FROM project WHERE workspace_id = ?";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_project_with_creator_as_admin_and_default_workflow() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Design Ops", "Design Ops", "DSG");

        EntityExchangeResult<ProjectResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(ProjectResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        ProjectDto projectDto = result.getResponseBody().getProjectDto();
        assertThat(projectDto.getName()).isEqualTo("Design Ops");
        assertThat(projectDto.getTag()).isEqualTo("dsg");
        assertThat(projectDto.getUsername()).isEqualTo("design-ops");
        assertThat(projectDto.getJoinMethod()).isEqualTo(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        assertThat(projectDto.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        assertThat(projectDto.getProjectState()).isEqualTo(ProjectStateType.ACTIVE);
        String projectId = projectDto.getProjectId();
        Map<String, Object> storedProject = jdbcTemplate.queryForMap(PROJECT_QUERY, WORKSPACE_ID, "Design Ops");
        assertThat(storedProject.get("project_id")).isEqualTo(projectId);
        assertThat(storedProject.get("initialized_by")).isEqualTo(MEMBER_ACCOUNT_ID);
        List<Map<String, Object>> projectMembers = jdbcTemplate.queryForList("SELECT account_id, role FROM project_member WHERE project_id = ? AND passive_id IS NULL", projectId);
        assertThat(projectMembers).hasSize(1);
        assertThat(projectMembers.getFirst().get("account_id")).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(projectMembers.getFirst().get("role")).isEqualTo(0);
        List<String> workflowStateGroups = jdbcTemplate.queryForList("SELECT workflow_state_group FROM project_workflow_status WHERE project_id = ? AND passive_id IS NULL", String.class, projectId);
        assertThat(workflowStateGroups).containsExactlyInAnyOrder("BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED");
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, projectId, "PROJECT_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", projectId)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "Design Ops");
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(1);
    }

    @Test
    void should_initialize_project_that_syncs_members_with_workspace() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Everyone", "everyone", "EVR");
        request.setJoinMethod(ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);

        EntityExchangeResult<ProjectResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(ProjectResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String projectId = result.getResponseBody().getProjectDto().getProjectId();
        List<String> projectMemberAccountIds = jdbcTemplate.queryForList("SELECT account_id FROM project_member WHERE project_id = ? AND passive_id IS NULL", String.class, projectId);
        assertThat(projectMemberAccountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        Integer roleOfSyncedMember = jdbcTemplate.queryForObject("SELECT role FROM project_member WHERE project_id = ? AND account_id = ?", Integer.class, projectId, MEMBER_ACCOUNT_ID);
        assertThat(roleOfSyncedMember).isEqualTo(ProjectMemberRoleType.MEMBER.getValue());
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<Map<String, Object>> activities = jdbcTemplate.queryForList("SELECT activity_type, performed_by, related_object_id FROM workspace_activity WHERE project_id = ? AND activity_type = 'MEMBER_JOIN'", projectId);
            assertThat(activities).hasSize(1);
            assertThat(activities.getFirst().get("activity_type")).isEqualTo("MEMBER_JOIN");
            assertThat(activities.getFirst().get("performed_by")).isEqualTo(OWNER_ACCOUNT_ID);
            assertThat(activities.getFirst().get("related_object_id")).isEqualTo(MEMBER_ACCOUNT_ID);
        });
    }

    @Test
    void should_initialize_project_with_restricted_task_visibility_on_pro_workspace() {
        ProjectInitializeRequest request = buildInitializeRequest(OUTSIDER_WORKSPACE_ID, "Secret", "secret", "SCR");
        request.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        EntityExchangeResult<ProjectResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(ProjectResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getProjectDto().getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        Map<String, Object> storedProject = jdbcTemplate.queryForMap(PROJECT_QUERY, OUTSIDER_WORKSPACE_ID, "Secret");
        assertThat(storedProject.get("task_visibility")).isEqualTo(1);
    }

    @Test
    void should_refuse_restricted_task_visibility_on_basic_workspace() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Secret", "secret", "SCR");
        request.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EXCEEDS_TIER_LIMITS_ERROR_CODE);
        assertThat(countProjects(WORKSPACE_ID)).isEqualTo(4);
    }

    @Test
    void should_refuse_project_initialization_when_name_is_taken() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Jinear IT", "fresh", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(PROJECT_NAME_TAKEN_ERROR_CODE);
        assertThat(countProjects(WORKSPACE_ID)).isEqualTo(4);
    }

    @Test
    void should_refuse_project_initialization_when_tag_is_taken() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "fresh", "JIT");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(PROJECT_TAG_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_project_initialization_when_username_is_taken() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "PIT", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(PROJECT_USERNAME_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_project_initialization_when_account_is_not_in_workspace() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "fresh", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countProjects(WORKSPACE_ID)).isEqualTo(4);
    }

    @Test
    void should_refuse_project_initialization_when_name_is_blank() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, " ", "fresh", "FRS");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_project_initialization_without_session() {
        ProjectInitializeRequest request = buildInitializeRequest(WORKSPACE_ID, "Fresh", "fresh", "FRS");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_every_project_of_workspace_for_workspace_owner() {
        EntityExchangeResult<ProjectListingResponse> result = restTestClient.get()
                .uri(PROJECT_BASE_URL + "/from-workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(ProjectListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> projectIds = result.getResponseBody().getProjectDtoList().stream()
                .map(ProjectDto::getProjectId)
                .toList();
        assertThat(projectIds).containsExactly(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);
    }

    @Test
    void should_list_only_own_projects_for_workspace_member() {
        EntityExchangeResult<ProjectListingResponse> result = restTestClient.get()
                .uri(PROJECT_BASE_URL + "/from-workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(ProjectListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> projectIds = result.getResponseBody().getProjectDtoList().stream()
                .map(ProjectDto::getProjectId)
                .toList();
        assertThat(projectIds).containsExactly(PROJECT_ID);
    }

    @Test
    void should_refuse_project_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(PROJECT_BASE_URL + "/from-workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_update_task_visibility_of_project_on_pro_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/task-visibility-type/{taskVisibilityType}", OUTSIDER_PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer taskVisibility = jdbcTemplate.queryForObject("SELECT task_visibility FROM project WHERE project_id = ?", Integer.class, OUTSIDER_PROJECT_ID);
        assertThat(taskVisibility).isEqualTo(1);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, OUTSIDER_PROJECT_ID, "PROJECT_TASK_VISIBILITY_TYPE_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", OUTSIDER_WORKSPACE_ID)
                .containsEntry("project_id", OUTSIDER_PROJECT_ID)
                .containsEntry("performed_by", OUTSIDER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OUTSIDER_ACCOUNT_ID)
                .containsEntry("old_state", "VISIBLE_TO_ALL_PROJECT_MEMBERS")
                .containsEntry("new_state", "OWNER_ASSIGNEE_AND_ADMINS");
    }

    @Test
    void should_accept_and_return_previous_names_of_values_in_json() {
        String body = """
                {"workspaceId": "it-workspace", "name": "Design Ops", "username": "Design Ops", "tag": "DSG",
                 "joinMethod": "FROM_PROJECT_ADMIN", "taskVisibility": "VISIBLE_TO_ALL_PROJECT_MEMBERS"}
                """;

        EntityExchangeResult<String> result = restTestClient.post()
                .uri(PROJECT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody())
                .contains("\"joinMethod\":\"FROM_PROJECT_ADMIN\"")
                .contains("\"taskVisibility\":\"VISIBLE_TO_ALL_PROJECT_MEMBERS\"");
        Map<String, Object> storedProject = jdbcTemplate.queryForMap(PROJECT_QUERY, WORKSPACE_ID, "Design Ops");
        assertThat(storedProject).containsEntry("join_method", "FROM_PROJECT_ADMIN");
    }

    @Test
    void should_accept_previous_name_of_task_visibility_in_path() {
        jdbcTemplate.update("UPDATE project SET task_visibility = 1 WHERE project_id = ?", OUTSIDER_PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/task-visibility-type/{taskVisibilityType}", OUTSIDER_PROJECT_ID, "VISIBLE_TO_ALL_PROJECT_MEMBERS")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer taskVisibility = jdbcTemplate.queryForObject("SELECT task_visibility FROM project WHERE project_id = ?", Integer.class, OUTSIDER_PROJECT_ID);
        assertThat(taskVisibility).isZero();
    }

    @Test
    void should_refuse_task_visibility_update_on_basic_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/task-visibility-type/{taskVisibilityType}", PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EXCEEDS_TIER_LIMITS_ERROR_CODE);
        Integer taskVisibility = jdbcTemplate.queryForObject("SELECT task_visibility FROM project WHERE project_id = ?", Integer.class, PROJECT_ID);
        assertThat(taskVisibility).isZero();
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_task_visibility_update_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/task-visibility-type/{taskVisibilityType}", PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_change_icon_and_icon_color_when_account_is_project_admin() {
        ProjectIconAndIconColorChangeRequest request = new ProjectIconAndIconColorChangeRequest();
        AppIconEnumType icon = AppIconEnumType.values()[0];
        request.setIcon(icon);
        request.setIconColor("ff8800");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/icon", PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String iconColor = jdbcTemplate.queryForObject("SELECT icon_color FROM project WHERE project_id = ?", String.class, PRIVATE_PROJECT_ID);
        assertThat(iconColor).isEqualTo("ff8800");
        Map<String, Object> iconActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PRIVATE_PROJECT_ID, "PROJECT_ICON_CHANGED");
        assertThat(iconActivity).containsEntry("old_state", null).containsEntry("new_state", icon.name());
        Map<String, Object> iconColorActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PRIVATE_PROJECT_ID, "PROJECT_ICON_COLOR_CHANGED");
        assertThat(iconColorActivity).containsEntry("old_state", null).containsEntry("new_state", "ff8800");
    }

    @Test
    void should_refuse_icon_change_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/icon", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(new ProjectIconAndIconColorChangeRequest())
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_archive_project_when_account_is_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/project-state/{projectState}", PRIVATE_PROJECT_ID, ProjectStateType.ARCHIVED)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer projectState = jdbcTemplate.queryForObject("SELECT project_state FROM project WHERE project_id = ?", Integer.class, PRIVATE_PROJECT_ID);
        assertThat(projectState).isEqualTo(ProjectStateType.ARCHIVED.getValue());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PRIVATE_PROJECT_ID, "PROJECT_STATE_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PRIVATE_PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "ACTIVE")
                .containsEntry("new_state", "ARCHIVED");
    }

    @Test
    void should_not_write_activity_when_project_state_is_already_the_requested_state() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/project-state/{projectState}", ARCHIVED_PROJECT_ID, ProjectStateType.ARCHIVED)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_project_state_update_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/project-state/{projectState}", PROJECT_ID, ProjectStateType.ARCHIVED)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer projectState = jdbcTemplate.queryForObject("SELECT project_state FROM project WHERE project_id = ?", Integer.class, PROJECT_ID);
        assertThat(projectState).isEqualTo(ProjectStateType.ACTIVE.getValue());
    }

    @Test
    void should_rename_project_when_account_is_workspace_owner() {
        EntityExchangeResult<BaseResponse> result = updateProjectName(OWNER_ACCOUNT_ID, PROJECT_ID, "Renamed IT");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveProjectName(PROJECT_ID)).isEqualTo("Renamed IT");
    }

    @Test
    void should_refuse_project_rename_when_name_is_taken() {
        String nameOfAnotherProject = retrieveProjectName(PRIVATE_PROJECT_ID);
        String currentName = retrieveProjectName(PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = updateProjectName(OWNER_ACCOUNT_ID, PROJECT_ID, nameOfAnotherProject);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(PROJECT_NAME_TAKEN_ERROR_CODE);
        assertThat(retrieveProjectName(PROJECT_ID)).isEqualTo(currentName);
    }

    @Test
    void should_refuse_project_rename_when_account_is_not_project_admin() {
        String currentName = retrieveProjectName(PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = updateProjectName(MEMBER_ACCOUNT_ID, PROJECT_ID, "Renamed IT");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(retrieveProjectName(PROJECT_ID)).isEqualTo(currentName);
    }

    @Test
    void should_refuse_project_rename_when_name_is_blank() {
        String currentName = retrieveProjectName(PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = updateProjectName(OWNER_ACCOUNT_ID, PROJECT_ID, " ");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(retrieveProjectName(PROJECT_ID)).isEqualTo(currentName);
    }

    private EntityExchangeResult<BaseResponse> updateProjectName(String accountId, String projectId, String name) {
        ProjectNameUpdateRequest request = new ProjectNameUpdateRequest();
        request.setName(name);
        return restTestClient.put()
                .uri(PROJECT_BASE_URL + "/{projectId}/name", projectId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private String retrieveProjectName(String projectId) {
        return jdbcTemplate.queryForObject("SELECT name FROM project WHERE project_id = ?", String.class, projectId);
    }

    private ProjectInitializeRequest buildInitializeRequest(String workspaceId, String name, String username, String tag) {
        ProjectInitializeRequest request = new ProjectInitializeRequest();
        request.setWorkspaceId(workspaceId);
        request.setName(name);
        request.setUsername(username);
        request.setTag(tag);
        return request;
    }

    private Integer countProjects(String workspaceId) {
        return jdbcTemplate.queryForObject(PROJECT_COUNT_QUERY, Integer.class, workspaceId);
    }
}

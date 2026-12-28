package co.jinear.core.controller.project;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.project.InitializeProjectWorkflowStatusRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/project_workflow_status_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/project_workflow_status_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class ProjectWorkflowStatusControllerIT extends BaseIT {

    private static final String WORKFLOW_STATUS_BASE_URL = "/v1/project/workflow-status";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String PROJECT_ID = "it-project";
    private static final String BACKLOG_STATUS_ID = "it-status-backlog";
    private static final String STARTED_STATUS_ID = "it-status-started";
    private static final String IN_REVIEW_STATUS_ID = "it-status-in-review";
    private static final String OUTSIDER_STARTED_STATUS_ID = "it-outsider-status-started";
    private static final String CANNOT_REMOVE_LAST_ERROR_CODE = "14020";
    private static final String REORDER_LIST_MISMATCH_ERROR_CODE = "14022";
    private static final String INVALID_COLOR_ERROR_CODE = "006";
    private static final String ICON_COLOR = "2863d9";
    private static final String ICON_AND_ICON_COLOR_UPDATE = "UPDATE project_workflow_status SET icon = ?, icon_color = ? WHERE project_workflow_status_id = ?";
    private static final String STATUS_ICON_QUERY = "SELECT icon FROM project_workflow_status WHERE project_workflow_status_id = ?";
    private static final String STATUS_ICON_COLOR_QUERY = "SELECT icon_color FROM project_workflow_status WHERE project_workflow_status_id = ?";
    private static final String STATUS_ORDER_QUERY = "SELECT \"order\" FROM project_workflow_status WHERE project_workflow_status_id = ?";
    private static final String STATUS_NAME_QUERY = "SELECT name FROM project_workflow_status WHERE project_workflow_status_id = ?";
    private static final String STATUS_PASSIVE_ID_QUERY = "SELECT passive_id FROM project_workflow_status WHERE project_workflow_status_id = ?";
    private static final String STATUS_ID_BY_NAME_QUERY = "SELECT project_workflow_status_id FROM project_workflow_status WHERE project_id = ? AND name = ?";
    private static final String STATUS_ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, related_object_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_project_workflow_statuses_grouped_and_ordered() {
        EntityExchangeResult<ProjectWorkflowStatusListingResponse> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/list", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(ProjectWorkflowStatusListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>> groupedStatuses = result.getResponseBody().getGroupedProjectWorkflowStatusListDto().getGroupedProjectWorkflowStatuses();
        assertThat(groupedStatuses).containsOnlyKeys(ProjectWorkflowStateGroup.values());
        List<String> startedStatusIds = groupedStatuses.get(ProjectWorkflowStateGroup.STARTED).stream()
                .map(ProjectWorkflowStatusDto::getProjectWorkflowStatusId)
                .toList();
        assertThat(startedStatusIds).containsExactly(STARTED_STATUS_ID, IN_REVIEW_STATUS_ID);
    }

    @Test
    void should_refuse_workflow_status_listing_when_account_has_no_project_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/list", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_workflow_status_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/list", PROJECT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_add_workflow_status_at_the_end_of_its_group() {
        InitializeProjectWorkflowStatusRequest request = buildInitializeRequest(ProjectWorkflowStateGroup.STARTED, "QA");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> storedStatus = jdbcTemplate.queryForMap("SELECT workspace_id, workflow_state_group, \"order\" FROM project_workflow_status WHERE project_id = ? AND name = ?", PROJECT_ID, "QA");
        assertThat(storedStatus.get("workspace_id")).isEqualTo("it-workspace");
        assertThat(storedStatus.get("workflow_state_group")).isEqualTo(ProjectWorkflowStateGroup.STARTED.name());
        assertThat(storedStatus.get("order")).isEqualTo(2);
        String storedStatusId = jdbcTemplate.queryForObject(STATUS_ID_BY_NAME_QUERY, String.class, PROJECT_ID, "QA");
        Map<String, Object> activity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, storedStatusId, "PROJECT_WORKFLOW_STATUS_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", "it-workspace")
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "QA");
    }

    @Test
    void should_refuse_adding_workflow_status_when_account_is_not_project_admin() {
        InitializeProjectWorkflowStatusRequest request = buildInitializeRequest(ProjectWorkflowStateGroup.STARTED, "QA");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer statusCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_workflow_status WHERE project_id = ? AND name = ?", Integer.class, PROJECT_ID, "QA");
        assertThat(statusCount).isZero();
    }

    @Test
    void should_refuse_adding_workflow_status_when_name_is_blank() {
        InitializeProjectWorkflowStatusRequest request = buildInitializeRequest(ProjectWorkflowStateGroup.STARTED, " ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_rename_workflow_status() {
        ProjectWorkflowStatusNameChangeRequest request = new ProjectWorkflowStatusNameChangeRequest();
        request.setName("Code Review");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}", PROJECT_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String name = jdbcTemplate.queryForObject(STATUS_NAME_QUERY, String.class, IN_REVIEW_STATUS_ID);
        assertThat(name).isEqualTo("Code Review");
        Map<String, Object> activity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, IN_REVIEW_STATUS_ID, "PROJECT_WORKFLOW_STATUS_NAME_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", "it-workspace")
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "In Review")
                .containsEntry("new_state", "Code Review");
    }

    @Test
    void should_refuse_renaming_workflow_status_of_another_project() {
        ProjectWorkflowStatusNameChangeRequest request = new ProjectWorkflowStatusNameChangeRequest();
        request.setName("Hijacked");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}", PROJECT_ID, OUTSIDER_STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        String name = jdbcTemplate.queryForObject(STATUS_NAME_QUERY, String.class, OUTSIDER_STARTED_STATUS_ID);
        assertThat(name).isEqualTo("Started");
    }

    @Test
    void should_change_icon_and_icon_color_of_workflow_status() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}/icon", PROJECT_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(readIconDatabaseValue(IN_REVIEW_STATUS_ID)).isEqualTo(AppIconEnumType.ROCKET.getValue());
        assertThat(readIconColor(IN_REVIEW_STATUS_ID)).isEqualTo(ICON_COLOR);
        Map<String, Object> iconActivity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, IN_REVIEW_STATUS_ID, "PROJECT_WORKFLOW_STATUS_ICON_CHANGED");
        assertThat(iconActivity)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "ROCKET");
        Map<String, Object> iconColorActivity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, IN_REVIEW_STATUS_ID, "PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED");
        assertThat(iconColorActivity)
                .containsEntry("old_state", null)
                .containsEntry("new_state", ICON_COLOR);
    }

    @Test
    void should_clear_icon_and_icon_color_of_workflow_status_when_both_are_null() {
        jdbcTemplate.update(ICON_AND_ICON_COLOR_UPDATE, AppIconEnumType.ROCKET.getValue(), ICON_COLOR, IN_REVIEW_STATUS_ID);
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(null, null);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}/icon", PROJECT_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(readIconDatabaseValue(IN_REVIEW_STATUS_ID)).isNull();
        assertThat(readIconColor(IN_REVIEW_STATUS_ID)).isNull();
    }

    @Test
    void should_list_icon_and_icon_color_of_workflow_status() {
        jdbcTemplate.update(ICON_AND_ICON_COLOR_UPDATE, AppIconEnumType.ROCKET.getValue(), ICON_COLOR, IN_REVIEW_STATUS_ID);

        EntityExchangeResult<ProjectWorkflowStatusListingResponse> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/list", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(ProjectWorkflowStatusListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<ProjectWorkflowStatusDto> startedStatuses = result.getResponseBody().getGroupedProjectWorkflowStatusListDto().getGroupedProjectWorkflowStatuses().get(ProjectWorkflowStateGroup.STARTED);
        ProjectWorkflowStatusDto statusWithoutIcon = startedStatuses.get(0);
        ProjectWorkflowStatusDto statusWithIcon = startedStatuses.get(1);
        assertThat(statusWithoutIcon.getIcon()).isNull();
        assertThat(statusWithoutIcon.getIconColor()).isNull();
        assertThat(statusWithIcon.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(statusWithIcon.getIconColor()).isEqualTo(ICON_COLOR);
    }

    @Test
    void should_refuse_changing_icon_color_to_an_invalid_color() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, "blue");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}/icon", PROJECT_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_COLOR_ERROR_CODE);
        assertThat(readIconDatabaseValue(IN_REVIEW_STATUS_ID)).isNull();
    }

    @Test
    void should_refuse_changing_icon_and_icon_color_when_account_is_not_project_admin() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}/icon", PROJECT_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(readIconDatabaseValue(IN_REVIEW_STATUS_ID)).isNull();
    }

    @Test
    void should_refuse_changing_icon_and_icon_color_of_workflow_status_of_another_project() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}/icon", PROJECT_ID, OUTSIDER_STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(readIconDatabaseValue(OUTSIDER_STARTED_STATUS_ID)).isNull();
    }

    @Test
    void should_swap_order_of_two_workflow_statuses() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/change-order/{projectWorkflowStatusId}/with/{replaceWithProjectWorkflowStatusId}", PROJECT_ID, STARTED_STATUS_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(readOrder(STARTED_STATUS_ID)).isEqualTo(1);
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isZero();
        Map<String, Object> activity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, PROJECT_ID, "PROJECT_WORKFLOW_STATUS_ORDER_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", "it-workspace")
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("new_state", "STARTED");
    }

    @Test
    void should_refuse_swapping_order_with_workflow_status_of_another_project() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/change-order/{projectWorkflowStatusId}/with/{replaceWithProjectWorkflowStatusId}", PROJECT_ID, STARTED_STATUS_ID, OUTSIDER_STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(readOrder(STARTED_STATUS_ID)).isZero();
    }

    @Test
    void should_reorder_workflow_statuses_of_a_group() {
        ProjectWorkflowStatusReorderRequest request = buildReorderRequest(List.of(IN_REVIEW_STATUS_ID, STARTED_STATUS_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/reorder", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isZero();
        assertThat(readOrder(STARTED_STATUS_ID)).isEqualTo(1);
        Map<String, Object> activity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, PROJECT_ID, "PROJECT_WORKFLOW_STATUS_ORDER_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", "it-workspace")
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("new_state", "STARTED");
    }

    @Test
    void should_refuse_reorder_when_list_does_not_match_the_group() {
        ProjectWorkflowStatusReorderRequest request = buildReorderRequest(List.of(IN_REVIEW_STATUS_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/reorder", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(REORDER_LIST_MISMATCH_ERROR_CODE);
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isEqualTo(1);
    }

    @Test
    void should_refuse_reorder_when_list_is_empty() {
        ProjectWorkflowStatusReorderRequest request = buildReorderRequest(List.of());

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/reorder", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_remove_workflow_status_and_close_the_order_gap() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}", PROJECT_ID, STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject(STATUS_PASSIVE_ID_QUERY, String.class, STARTED_STATUS_ID);
        assertThat(passiveId).isNotNull();
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isZero();
        Map<String, Object> activity = jdbcTemplate.queryForMap(STATUS_ACTIVITY_SQL, STARTED_STATUS_ID, "PROJECT_WORKFLOW_STATUS_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", "it-workspace")
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "Started")
                .containsEntry("new_state", null);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(1);
    }

    @Test
    void should_refuse_removing_the_last_workflow_status_of_a_group() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}", PROJECT_ID, BACKLOG_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CANNOT_REMOVE_LAST_ERROR_CODE);
        String passiveId = jdbcTemplate.queryForObject(STATUS_PASSIVE_ID_QUERY, String.class, BACKLOG_STATUS_ID);
        assertThat(passiveId).isNull();
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_removing_workflow_status_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{projectId}/{projectWorkflowStatusId}", PROJECT_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        String passiveId = jdbcTemplate.queryForObject(STATUS_PASSIVE_ID_QUERY, String.class, IN_REVIEW_STATUS_ID);
        assertThat(passiveId).isNull();
    }

    private InitializeProjectWorkflowStatusRequest buildInitializeRequest(ProjectWorkflowStateGroup workflowStateGroup, String name) {
        InitializeProjectWorkflowStatusRequest request = new InitializeProjectWorkflowStatusRequest();
        request.setWorkflowStateGroup(workflowStateGroup);
        request.setName(name);
        return request;
    }

    private ProjectWorkflowStatusReorderRequest buildReorderRequest(List<String> orderedProjectWorkflowStatusIds) {
        ProjectWorkflowStatusReorderRequest request = new ProjectWorkflowStatusReorderRequest();
        request.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        request.setOrderedProjectWorkflowStatusIds(orderedProjectWorkflowStatusIds);
        return request;
    }

    private ProjectWorkflowStatusIconAndIconColorChangeRequest buildIconAndIconColorChangeRequest(AppIconEnumType icon, String iconColor) {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = new ProjectWorkflowStatusIconAndIconColorChangeRequest();
        request.setIcon(icon);
        request.setIconColor(iconColor);
        return request;
    }

    private Integer readIconDatabaseValue(String projectWorkflowStatusId) {
        return jdbcTemplate.queryForObject(STATUS_ICON_QUERY, Integer.class, projectWorkflowStatusId);
    }

    private String readIconColor(String projectWorkflowStatusId) {
        return jdbcTemplate.queryForObject(STATUS_ICON_COLOR_QUERY, String.class, projectWorkflowStatusId);
    }

    private Integer readOrder(String projectWorkflowStatusId) {
        return jdbcTemplate.queryForObject(STATUS_ORDER_QUERY, Integer.class, projectWorkflowStatusId);
    }
}

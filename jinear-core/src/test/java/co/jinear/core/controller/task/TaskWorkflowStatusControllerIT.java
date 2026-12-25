package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskWorkflowStatusControllerIT extends BaseIT {

    private static final String TASK_WORKFLOW_STATUS_URL = "/v1/task/workflow-status/{taskId}/{workflowStatusId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String BACKLOG_STATUS_ID = "it-status-backlog";
    private static final String STARTED_STATUS_ID = "it-status-started";
    private static final String COMPLETED_STATUS_ID = "it-status-completed";
    private static final String OTHER_PROJECT_STATUS_ID = "it-task-hidden-status-backlog";
    private static final String OTHER_WORKSPACE_STATUS_ID = "it-outsider-status-started";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String STATUS_NOT_IN_TASK_PROJECT_ERROR_CODE = "18501";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_update_task_workflow_status() {
        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getWorkflowStatusId()).isEqualTo(STARTED_STATUS_ID);
        assertThat(taskDto.getWorkflowStatus().getName()).isEqualTo("Started");
        assertThat(taskDto.getWorkflowStatus().getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.STARTED);
        assertThat(retrieveWorkflowStatusId(FIRST_TASK_ID)).isEqualTo(STARTED_STATUS_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap("select old_state, new_state, performed_by from workspace_activity where task_id = ? and activity_type = 'TASK_UPDATE_WORKFLOW_STATUS'", FIRST_TASK_ID);
        assertThat(activity).containsEntry("old_state", BACKLOG_STATUS_ID);
        assertThat(activity).containsEntry("new_state", STARTED_STATUS_ID);
        assertThat(activity).containsEntry("performed_by", MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_complete_task() {
        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, COMPLETED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getWorkflowStatus().getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.COMPLETED);
        assertThat(retrieveWorkflowStatusId(FIRST_TASK_ID)).isEqualTo(COMPLETED_STATUS_ID);
    }

    @Test
    void should_refuse_workflow_status_update_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, HIDDEN_CHILD_TASK_ID, STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveWorkflowStatusId(HIDDEN_CHILD_TASK_ID)).isEqualTo("it-task-hidden-status-backlog");
    }

    @Test
    void should_refuse_workflow_status_update_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(retrieveWorkflowStatusId(FIRST_TASK_ID)).isEqualTo(BACKLOG_STATUS_ID);
    }

    @Test
    void should_return_not_found_when_workflow_status_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, "it-status-missing")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
        assertThat(retrieveWorkflowStatusId(FIRST_TASK_ID)).isEqualTo(BACKLOG_STATUS_ID);
    }

    @Test
    void should_refuse_workflow_status_of_another_project_in_the_same_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, OTHER_PROJECT_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(STATUS_NOT_IN_TASK_PROJECT_ERROR_CODE);
        assertThat(retrieveWorkflowStatusId(FIRST_TASK_ID)).isEqualTo(BACKLOG_STATUS_ID);
        assertThat(countStatusUpdateActivities(FIRST_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_workflow_status_of_another_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, OTHER_WORKSPACE_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(STATUS_NOT_IN_TASK_PROJECT_ERROR_CODE);
        assertThat(retrieveWorkflowStatusId(FIRST_TASK_ID)).isEqualTo(BACKLOG_STATUS_ID);
        assertThat(countStatusUpdateActivities(FIRST_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_workflow_status_update_without_session() {
        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(TASK_WORKFLOW_STATUS_URL, FIRST_TASK_ID, STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private Integer countStatusUpdateActivities(String taskId) {
        return jdbcTemplate.queryForObject("select count(*) from workspace_activity where task_id = ? and activity_type = 'TASK_UPDATE_WORKFLOW_STATUS'", Integer.class, taskId);
    }

    private String retrieveWorkflowStatusId(String taskId) {
        return jdbcTemplate.queryForObject("select workflow_status_id from task where task_id = ?", String.class, taskId);
    }
}

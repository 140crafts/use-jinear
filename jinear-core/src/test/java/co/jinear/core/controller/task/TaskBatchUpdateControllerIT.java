package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.BaseRequest;
import co.jinear.core.model.request.task.TaskBatchAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchDatesUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchTopicUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchWorkflowStatusUpdateRequest;
import co.jinear.core.model.request.task.TaskIdWithDatesUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskBatchUpdateControllerIT extends BaseIT {

    private static final String STATUS_URL = "/v1/task/batch-update/workflow-status";
    private static final String TOPIC_URL = "/v1/task/batch-update/topic";
    private static final String ASSIGNEE_URL = "/v1/task/batch-update/assignee";
    private static final String DATES_URL = "/v1/task/batch-update/dates";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String SECOND_TASK_ID = "it-task-second";
    private static final String SUBTASK_ID = "it-task-subtask";
    private static final String HIDDEN_PARENT_TASK_ID = "it-task-hidden-parent";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String OTHER_WORKSPACE_TASK_ID = "it-task-outsider";
    private static final String STARTED_STATUS_ID = "it-status-started";
    private static final String BACKLOG_STATUS_ID = "it-status-backlog";
    private static final String TOPIC_ID = "it-task-topic";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String STATUS_NOT_IN_TASK_PROJECT_ERROR_CODE = "18501";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void deleteNotifications() {
        jdbcTemplate.update("delete from notification_event where workspace_id = ?", WORKSPACE_ID);
    }

    @Test
    void should_update_status_of_each_task_and_add_activity_only_to_changed_tasks() {
        EntityExchangeResult<BaseResponse> result = put(STATUS_URL, MEMBER_ACCOUNT_ID, buildStatusRequest(STARTED_STATUS_ID, FIRST_TASK_ID, SECOND_TASK_ID, SUBTASK_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveColumnOfTasks("workflow_status_id", FIRST_TASK_ID, SECOND_TASK_ID, SUBTASK_ID)).containsOnly(STARTED_STATUS_ID);
        List<Map<String, Object>> activities = jdbcTemplate.queryForList("select task_id, old_state, new_state, performed_by from workspace_activity where activity_type = 'TASK_UPDATE_WORKFLOW_STATUS' and workspace_id = ? order by task_id", WORKSPACE_ID);
        assertThat(activities).extracting(activity -> activity.get("task_id")).containsExactly(FIRST_TASK_ID, SUBTASK_ID);
        assertThat(activities).allSatisfy(activity -> assertThat(activity)
                .containsEntry("old_state", BACKLOG_STATUS_ID)
                .containsEntry("new_state", STARTED_STATUS_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID));
    }

    @Test
    void should_store_one_summary_notification_for_a_subscriber_of_many_changed_tasks() {
        jdbcTemplate.update("update account_communication_permission set push_notification = true where account_id = ?", OWNER_ACCOUNT_ID);
        jdbcTemplate.update("insert into task_subscription (task_subscription_id, task_id, account_id, idate) values ('it-batch-subscription', ?, ?, current_timestamp)", SUBTASK_ID, OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = put(STATUS_URL, MEMBER_ACCOUNT_ID, buildStatusRequest(STARTED_STATUS_ID, FIRST_TASK_ID, SUBTASK_ID));
        List<Map<String, Object>> notifications = jdbcTemplate.queryForList("select account_id, project_id, task_id, title, text, launch_url from notification_event where workspace_id = ?", WORKSPACE_ID);
        jdbcTemplate.update("delete from task_subscription where task_subscription_id = 'it-batch-subscription'");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst())
                .containsEntry("account_id", OWNER_ACCOUNT_ID)
                .containsEntry("project_id", "it-project")
                .containsEntry("task_id", null)
                .containsEntry("title", "Task Workflow Status Changed (2 Tasks)")
                .containsEntry("text", "[jit-1] Write release notes, [jit-3] Draft changelog")
                .containsEntry("launch_url", "https://app.jinear.test/jinear-it/tasks/jit/tasks");
    }

    @Test
    void should_change_no_task_when_status_is_in_another_project_than_one_task() {
        EntityExchangeResult<BaseResponse> result = put(STATUS_URL, OWNER_ACCOUNT_ID, buildStatusRequest(STARTED_STATUS_ID, FIRST_TASK_ID, HIDDEN_CHILD_TASK_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(STATUS_NOT_IN_TASK_PROJECT_ERROR_CODE);
        assertThat(retrieveColumnOfTasks("workflow_status_id", FIRST_TASK_ID)).containsExactly(BACKLOG_STATUS_ID);
        assertThat(countActivities()).isZero();
    }

    @Test
    void should_change_no_task_when_one_task_is_hidden_from_account() {
        EntityExchangeResult<BaseResponse> result = put(ASSIGNEE_URL, MEMBER_ACCOUNT_ID, buildAssigneeRequest(MEMBER_ACCOUNT_ID, SUBTASK_ID, HIDDEN_CHILD_TASK_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveColumnOfTasks("assigned_to", SUBTASK_ID, HIDDEN_CHILD_TASK_ID)).containsOnlyNulls();
        assertThat(countActivities()).isZero();
    }

    @Test
    void should_change_no_task_when_one_task_is_in_another_workspace() {
        EntityExchangeResult<BaseResponse> result = put(ASSIGNEE_URL, OWNER_ACCOUNT_ID, buildAssigneeRequest(MEMBER_ACCOUNT_ID, SUBTASK_ID, OTHER_WORKSPACE_TASK_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
        assertThat(retrieveColumnOfTasks("assigned_to", SUBTASK_ID)).containsOnlyNulls();
    }

    @Test
    void should_give_the_next_topic_numbers_to_tasks_that_get_the_topic() {
        TaskBatchTopicUpdateRequest request = buildTopicRequest(TOPIC_ID, FIRST_TASK_ID, SECOND_TASK_ID, SUBTASK_ID);

        EntityExchangeResult<BaseResponse> result = put(TOPIC_URL, MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveColumnOfTasks("topic_id", FIRST_TASK_ID, SECOND_TASK_ID, SUBTASK_ID)).containsOnly(TOPIC_ID);
        List<Integer> topicTagNumbers = jdbcTemplate.queryForList("select topic_tag_no from task where task_id in (?, ?) order by task_id", Integer.class, SECOND_TASK_ID, SUBTASK_ID);
        assertThat(topicTagNumbers).containsExactly(2, 3);
    }

    @Test
    void should_remove_topic_when_topic_is_missing() {
        EntityExchangeResult<BaseResponse> result = put(TOPIC_URL, MEMBER_ACCOUNT_ID, buildTopicRequest(null, FIRST_TASK_ID, SECOND_TASK_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveColumnOfTasks("topic_id", FIRST_TASK_ID, SECOND_TASK_ID)).containsOnlyNulls();
        assertThat(countActivities()).isEqualTo(1);
    }

    @Test
    void should_assign_tasks_of_different_projects_and_subscribe_the_assignee() {
        EntityExchangeResult<BaseResponse> result = put(ASSIGNEE_URL, OWNER_ACCOUNT_ID, buildAssigneeRequest(MEMBER_ACCOUNT_ID, SUBTASK_ID, HIDDEN_PARENT_TASK_ID));
        List<String> subscribedTaskIds = jdbcTemplate.queryForList("select task_id from task_subscription where account_id = ? and task_id in (?, ?) and passive_id is null", String.class, MEMBER_ACCOUNT_ID, SUBTASK_ID, HIDDEN_PARENT_TASK_ID);
        jdbcTemplate.update("delete from task_subscription where task_id in (?, ?)", SUBTASK_ID, HIDDEN_PARENT_TASK_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveColumnOfTasks("assigned_to", SUBTASK_ID, HIDDEN_PARENT_TASK_ID)).containsOnly(MEMBER_ACCOUNT_ID);
        assertThat(subscribedTaskIds).containsExactlyInAnyOrder(SUBTASK_ID, HIDDEN_PARENT_TASK_ID);
    }

    @Test
    void should_give_each_task_its_own_dates() {
        TaskBatchDatesUpdateRequest request = buildDatesRequest(
                buildDates(SECOND_TASK_ID, "2026-12-08T09:00:00Z", "2026-12-10T17:00:00Z"),
                buildDates(SUBTASK_ID, "2026-12-09T09:00:00Z", "2026-12-11T17:00:00Z"));

        EntityExchangeResult<BaseResponse> result = put(DATES_URL, MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<Integer> dueDays = jdbcTemplate.queryForList("select extract(day from due_date) from task where task_id in (?, ?) order by task_id", Integer.class, SECOND_TASK_ID, SUBTASK_ID);
        assertThat(dueDays).containsExactly(10, 11);
        assertThat(countActivities()).isEqualTo(4);
    }

    @Test
    void should_change_no_dates_when_dates_of_one_task_are_in_wrong_order() {
        TaskBatchDatesUpdateRequest request = buildDatesRequest(
                buildDates(FIRST_TASK_ID, "2026-12-08T09:00:00Z", "2026-12-10T17:00:00Z"),
                buildDates(SUBTASK_ID, "2026-12-12T09:00:00Z", "2026-12-11T17:00:00Z"));

        EntityExchangeResult<BaseResponse> result = put(DATES_URL, MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(retrieveColumnOfTasks("due_date", SUBTASK_ID)).containsOnlyNulls();
        assertThat(countActivities()).isZero();
    }

    @Test
    void should_refuse_empty_and_too_long_task_lists() {
        TaskBatchAssigneeUpdateRequest requestWithoutTasks = buildAssigneeRequest(MEMBER_ACCOUNT_ID);
        TaskBatchAssigneeUpdateRequest requestWithTooManyTasks = buildAssigneeRequest(MEMBER_ACCOUNT_ID);
        requestWithTooManyTasks.setTaskIds(Collections.nCopies(101, SUBTASK_ID));

        EntityExchangeResult<BaseResponse> resultWithoutTasks = put(ASSIGNEE_URL, MEMBER_ACCOUNT_ID, requestWithoutTasks);
        EntityExchangeResult<BaseResponse> resultWithTooManyTasks = put(ASSIGNEE_URL, MEMBER_ACCOUNT_ID, requestWithTooManyTasks);

        assertThat(resultWithoutTasks.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resultWithTooManyTasks.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(retrieveColumnOfTasks("assigned_to", SUBTASK_ID)).containsOnlyNulls();
    }

    private EntityExchangeResult<BaseResponse> put(String url, String accountId, BaseRequest request) {
        return restTestClient.put()
                .uri(url)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private List<String> retrieveColumnOfTasks(String columnName, String... taskIds) {
        String placeholders = String.join(", ", Collections.nCopies(taskIds.length, "?"));
        return jdbcTemplate.queryForList("select " + columnName + " from task where task_id in (" + placeholders + ")", String.class, (Object[]) taskIds);
    }

    private Integer countActivities() {
        return jdbcTemplate.queryForObject("select count(*) from workspace_activity where workspace_id = ?", Integer.class, WORKSPACE_ID);
    }

    private TaskBatchWorkflowStatusUpdateRequest buildStatusRequest(String workflowStatusId, String... taskIds) {
        TaskBatchWorkflowStatusUpdateRequest request = new TaskBatchWorkflowStatusUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of(taskIds));
        request.setWorkflowStatusId(workflowStatusId);
        return request;
    }

    private TaskBatchTopicUpdateRequest buildTopicRequest(String topicId, String... taskIds) {
        TaskBatchTopicUpdateRequest request = new TaskBatchTopicUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of(taskIds));
        request.setTopicId(topicId);
        return request;
    }

    private TaskBatchAssigneeUpdateRequest buildAssigneeRequest(String assigneeId, String... taskIds) {
        TaskBatchAssigneeUpdateRequest request = new TaskBatchAssigneeUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of(taskIds));
        request.setAssigneeId(assigneeId);
        return request;
    }

    private TaskBatchDatesUpdateRequest buildDatesRequest(TaskIdWithDatesUpdateRequest... datesOfTasks) {
        TaskBatchDatesUpdateRequest request = new TaskBatchDatesUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setDatesOfTasks(List.of(datesOfTasks));
        return request;
    }

    private TaskIdWithDatesUpdateRequest buildDates(String taskId, String assignedDate, String dueDate) {
        TaskIdWithDatesUpdateRequest datesOfTask = new TaskIdWithDatesUpdateRequest();
        datesOfTask.setTaskId(taskId);
        datesOfTask.setAssignedDate(ZonedDateTime.parse(assignedDate));
        datesOfTask.setDueDate(ZonedDateTime.parse(dueDate));
        datesOfTask.setHasPreciseAssignedDate(true);
        datesOfTask.setHasPreciseDueDate(true);
        return datesOfTask;
    }
}

package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.request.task.TaskUpdateTitleRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.task.taskreachout.PendingTaskNotificationSendService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class PendingTaskNotificationIT extends BaseIT {

    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String TASK_ID = "it-task-first";

    @Autowired
    private PendingTaskNotificationSendService pendingTaskNotificationSendService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void allowPushNotificationsOfOwner() {
        jdbcTemplate.update("update account_communication_permission set push_notification = true where account_id = ?", OWNER_ACCOUNT_ID);
    }

    @Test
    void should_store_one_notification_with_each_change_after_thirty_seconds_without_a_change() {
        updateTitle(MEMBER_ACCOUNT_ID, "Write the release post");
        updateStatus("it-status-started");
        updateTitle(MEMBER_ACCOUNT_ID, "Write the release blog post");

        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();
        List<Map<String, Object>> notificationsWhileChanging = retrieveNotifications();
        sendAfterThirtySecondsWithoutAChange();
        sendAfterThirtySecondsWithoutAChange();

        List<Map<String, Object>> notifications = retrieveNotifications();
        assertThat(notificationsWhileChanging).isEmpty();
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst())
                .containsEntry("account_id", OWNER_ACCOUNT_ID)
                .containsEntry("sender_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("title", "Task Title Changed, Task Workflow Status Changed")
                .containsEntry("text", "[jit-1] Write the release blog post")
                .containsEntry("type", 1)
                .containsEntry("launch_url", "https://app.jinear.test/jinear-it/task/jit-1");
        assertThat(countPendingNotifications()).isZero();
    }

    @Test
    void should_combine_the_changes_of_different_people() {
        updateTitle(MEMBER_ACCOUNT_ID, "Write the release post");
        updateTitle(OWNER_ACCOUNT_ID, "Write the release blog post");

        sendAfterThirtySecondsWithoutAChange();

        List<Map<String, Object>> notifications = retrieveNotifications();
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst())
                .containsEntry("title", "Task Title Changed")
                .containsEntry("sender_session_id", null);
    }

    @Test
    void should_store_the_notification_of_a_comment_at_once() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment("<p>Ready</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri("/v1/task/comment")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus().is2xxSuccessful()).isTrue();
        assertThat(retrieveNotifications())
                .extracting(notification -> notification.get("title"))
                .containsExactly("New Comment Added");
        assertThat(countPendingNotifications()).isZero();
    }

    private void updateTitle(String accountId, String title) {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle(title);
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri("/v1/task/update/{taskId}/title", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }

    private void updateStatus(String workflowStatusId) {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri("/v1/task/workflow-status/{taskId}/{workflowStatusId}", TASK_ID, workflowStatusId)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }

    private void sendAfterThirtySecondsWithoutAChange() {
        jdbcTemplate.update("update pending_task_notification set idate = dateadd('SECOND', -31, idate) where task_id = ?", TASK_ID);
        pendingTaskNotificationSendService.sendPendingNotificationsOfTasksNotBeingChanged();
    }

    private List<Map<String, Object>> retrieveNotifications() {
        return jdbcTemplate.queryForList("select account_id, sender_session_id, title, text, \"type\", launch_url from notification_event where task_id = ?", TASK_ID);
    }

    private Integer countPendingNotifications() {
        return jdbcTemplate.queryForObject("select count(*) from pending_task_notification", Integer.class);
    }
}

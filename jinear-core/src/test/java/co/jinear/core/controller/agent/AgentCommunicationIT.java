package co.jinear.core.controller.agent;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.request.account.SetCommunicationPermissionsRequest;
import co.jinear.core.model.request.notification.NotificationTargetInitializeRequest;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AgentCommunicationIT extends BaseIT {

    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String TASK_ID = "it-task-first";
    private static final String STARTED_STATUS_ID = "it-status-started";
    private static final String PERMISSION_CHANGE_NOT_ALLOWED_ERROR_CODE = "16011";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String agentAccountId;

    @BeforeEach
    void createAgentAndAssignTask() {
        agentAccountId = createAgent();
        assertThat(send(HttpMethod.POST, "/v1/project/member", OWNER_ACCOUNT_ID, Map.of("accountId", agentAccountId, "projectId", PROJECT_ID, "role", "MEMBER")).getStatus())
                .isEqualTo(HttpStatus.OK);
        TaskAssigneeUpdateRequest assigneeRequest = new TaskAssigneeUpdateRequest();
        assigneeRequest.setAssigneeId(agentAccountId);
        assertThat(send(HttpMethod.PUT, "/v1/task/update/" + TASK_ID + "/assignee", OWNER_ACCOUNT_ID, assigneeRequest).getStatus())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_not_notify_an_agent_when_a_task_assigned_to_it_changes() {
        EntityExchangeResult<JsonNode> statusChanged = send(HttpMethod.PUT, "/v1/task/workflow-status/" + TASK_ID + "/" + STARTED_STATUS_ID, OWNER_ACCOUNT_ID, Map.of());
        EntityExchangeResult<JsonNode> commented = addComment("<p>Please start</p>");

        assertThat(statusChanged.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(commented.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(count("select count(*) from task_subscription where task_id = ? and account_id = ? and passive_id is null", TASK_ID, agentAccountId)).isEqualTo(1);
        assertThat(count("select count(*) from notification_event where account_id = ?", agentAccountId)).isZero();
        assertThatEveryPermissionOfAgentIsOff();
    }

    @Test
    void should_store_only_a_silent_notification_when_an_agent_is_mentioned() {
        EntityExchangeResult<JsonNode> commented = addComment("<p>Hi <span data-type=\"mention\" data-account-id=\"" + agentAccountId + "\">@name</span></p>");

        assertThat(commented.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<Boolean> silentStates = jdbcTemplate.queryForList("select is_silent from notification_event where account_id = ?", Boolean.class, agentAccountId);
        assertThat(silentStates).containsExactly(true);
    }

    @Test
    void should_refuse_to_change_the_communication_permissions_of_an_agent() {
        SetCommunicationPermissionsRequest request = new SetCommunicationPermissionsRequest();
        request.setEmail(Boolean.TRUE);
        request.setPushNotification(Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = send(HttpMethod.POST, "/v1/account/communication-permission", agentAccountId, request);

        assertThatPermissionChangeIsRefused(result);
        assertThatEveryPermissionOfAgentIsOff();
    }

    @Test
    void should_refuse_to_register_a_push_notification_target_for_an_agent() {
        NotificationTargetInitializeRequest request = new NotificationTargetInitializeRequest();
        request.setExternalTargetId("agent-push-token");
        request.setProviderType(NotificationProviderType.FIREBASE);

        EntityExchangeResult<JsonNode> result = send(HttpMethod.POST, "/v1/notification/target", agentAccountId, request);

        assertThatPermissionChangeIsRefused(result);
        assertThat(count("select count(*) from notification_target where account_id = ?", agentAccountId)).isZero();
        assertThatEveryPermissionOfAgentIsOff();
    }

    private String createAgent() {
        EntityExchangeResult<JsonNode> created = send(HttpMethod.POST, "/v1/agent/workspace/" + WORKSPACE_ID, OWNER_ACCOUNT_ID,
                Map.of("name", "Review Bot", "scopes", List.of("workspace:read", "tasks:read")));
        assertThat(created.getStatus()).isEqualTo(HttpStatus.CREATED);
        return created.getResponseBody().at("/data/accountId").asString();
    }

    private EntityExchangeResult<JsonNode> addComment(String comment) {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment(comment);
        return send(HttpMethod.POST, "/v1/task/comment", OWNER_ACCOUNT_ID, request);
    }

    private EntityExchangeResult<JsonNode> send(HttpMethod method, String url, String accountId, Object body) {
        return restTestClient.method(method)
                .uri(url)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private void assertThatPermissionChangeIsRefused(EntityExchangeResult<JsonNode> result) {
        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(PERMISSION_CHANGE_NOT_ALLOWED_ERROR_CODE);
    }

    private void assertThatEveryPermissionOfAgentIsOff() {
        Map<String, Object> permissions = jdbcTemplate.queryForMap("select email, push_notification from account_communication_permission where account_id = ?", agentAccountId);
        assertThat(permissions).containsEntry("email", false).containsEntry("push_notification", false);
    }

    private Long count(String sql, Object... arguments) {
        return jdbcTemplate.queryForObject(sql, Long.class, arguments);
    }
}

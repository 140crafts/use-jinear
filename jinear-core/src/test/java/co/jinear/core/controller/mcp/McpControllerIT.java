package co.jinear.core.controller.mcp;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.configuration.BaseIT;
import co.jinear.core.manager.mcp.McpProtocolManager;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.entity.mcp.McpToolCallLog;
import co.jinear.core.model.enumtype.mcp.McpToolCallStatus;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.schema.McpMentionDescriptions;
import co.jinear.core.repository.mcp.McpToolCallLogRepository;
import co.jinear.core.system.oauth.OauthTokenHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.awaitility.Awaitility.await;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/mcp_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/mcp_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class McpControllerIT extends BaseIT {

    private static final String MCP_URL = "/mcp";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OWNER_CONNECTION_ID = "it-oauth-connection-owner";
    private static final String OUTSIDER_CONNECTION_ID = "it-oauth-connection-outsider";
    private static final String OWNER_CONNECTION_SESSION_INFO_ID = "it-oauth-session-owner";
    private static final String TOPIC_ACTIVITY_SQL = "select performed_by, performed_by_session_id, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String MENTIONED_ACCOUNT_ID = "01mentionedprojectmember00";
    private static final String NOTIFICATION_TITLES_SQL = "select title from notification_event where account_id = ?";
    private static final String BATCH_CHANGED_TASKS_SQL = "select workflow_status_id, topic_id, assigned_to, assigned_date, extract(day from due_date) as due_day "
            + "from task where task_id in ('it-task-first', 'it-task-subtask') order by task_id";
    private static final String REVOKED_CONNECTION_ID = "it-oauth-connection-revoked";
    private static final String CLIENT_ID = "https://assistant.jinear.test/client.json";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String RESOURCE_METADATA = "https://api.jinear.test/.well-known/oauth-protected-resource/mcp";
    private static final String EVERY_SCOPE = Arrays.stream(OauthScope.values())
            .map(OauthScope::getValue)
            .collect(Collectors.joining(" "));
    private static final String AUTHENTICATION_CHALLENGE = "Bearer error=\"invalid_token\", "
            + "error_description=\"Authentication is required.\", "
            + "resource_metadata=\"" + RESOURCE_METADATA + "\", "
            + "scope=\"" + EVERY_SCOPE + "\"";
    private static final Set<String> OWNER_SCOPES = Set.of("workspace:read", "tasks:read", "tasks:write", "notes:read", "notes:write");
    private static final String INITIALIZE = """
            {"jsonrpc":"2.0","id":1,"method":"initialize",
             "params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"it","version":"1"}}}
            """;
    private static final String TOOLS_LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}";

    @Autowired
    private OauthTokenHelper oauthTokenHelper;

    @Autowired
    private McpToolCallLogRepository mcpToolCallLogRepository;

    @Autowired
    private McpToolRegistry mcpToolRegistry;

    @Autowired
    private McpProperties mcpProperties;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void restoreMcpSwitch() {
        mcpProperties.setEnabled(Boolean.TRUE);
    }

    @Test
    void should_initialize_session_with_the_requested_protocol_version() {
        String token = ownerToken(OWNER_SCOPES);

        EntityExchangeResult<JsonNode> result = postWithToken(token, INITIALIZE);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode body = result.getResponseBody();
        assertThat(body.at("/id").asInt()).isEqualTo(1);
        assertThat(body.at("/result/protocolVersion").asString()).isEqualTo(McpProtocolManager.PREFERRED_PROTOCOL_VERSION);
        assertThat(body.at("/result/serverInfo/name").asString()).isEqualTo("jinear");
        assertThat(body.at("/result/capabilities/tools").isMissingNode()).isFalse();
        assertThat(body.at("/result/instructions").asString()).isNotBlank();
    }

    @Test
    void should_list_every_registered_tool() {
        String token = ownerToken(OWNER_SCOPES);

        EntityExchangeResult<JsonNode> result = postWithToken(token, TOOLS_LIST);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode tools = result.getResponseBody().at("/result/tools");
        List<String> toolNames = tools.valueStream()
                .map(tool -> tool.path("name").asString())
                .toList();
        assertThat(toolNames).hasSize(mcpToolRegistry.all().size());
        assertThat(toolNames).contains("get_context", "list_workflow_statuses", "create_topic", "list_topics");
    }

    @Test
    void should_call_a_read_tool_against_the_seeded_workspace() {
        String token = ownerToken(OWNER_SCOPES);
        String body = toolCall("list_workflow_statuses", "{\"projectId\":\"" + PROJECT_ID + "\"}");

        EntityExchangeResult<JsonNode> result = postWithToken(token, body);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode callResult = result.getResponseBody().at("/result");
        assertThat(callResult.path("isError").asBoolean()).isFalse();
        List<String> statusIds = callResult.at("/structuredContent/items").valueStream()
                .map(status -> status.path("workflowStatusId").asString())
                .toList();
        assertThat(statusIds).containsExactlyInAnyOrder("it-status-backlog", "it-status-not-started", "it-status-started",
                "it-status-completed", "it-status-cancelled");
        awaitCallLog("list_workflow_statuses", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
    }

    @Test
    void should_list_the_workspaces_of_the_token_owner() {
        String token = ownerToken(OWNER_SCOPES);
        String body = toolCall("list_workspaces", "{}");

        EntityExchangeResult<JsonNode> result = postWithToken(token, body);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode items = result.getResponseBody().at("/result/structuredContent/items");
        assertThat(items.valueStream().map(workspace -> workspace.path("workspaceId").asString()).toList()).containsExactly(WORKSPACE_ID);
        assertThat(items.at("/0/title").asString()).isEqualTo("Jinear IT");
        awaitCallLog("list_workspaces", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
    }

    @Test
    void should_create_topic_with_a_write_tool_and_read_it_back() {
        String token = ownerToken(OWNER_SCOPES);
        String createBody = toolCall("create_topic",
                "{\"workspaceId\":\"" + WORKSPACE_ID + "\",\"projectId\":\"" + PROJECT_ID + "\",\"name\":\"Frontend\",\"tag\":\"FE\",\"color\":\"1C7ED6\"}");
        String listBody = toolCall("list_topics", "{\"projectId\":\"" + PROJECT_ID + "\"}");

        EntityExchangeResult<JsonNode> created = postWithToken(token, createBody);
        EntityExchangeResult<JsonNode> listed = postWithToken(token, listBody);

        assertThat(created.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode topic = created.getResponseBody().at("/result/structuredContent/topic");
        assertThat(created.getResponseBody().at("/result/isError").asBoolean()).isFalse();
        assertThat(topic.path("topicId").asString()).isNotBlank();
        assertThat(topic.path("name").asString()).isEqualTo("Frontend");
        assertThat(topic.path("tag").asString()).isEqualTo("fe");
        JsonNode listedTopics = listed.getResponseBody().at("/result/structuredContent/items");
        assertThat(listedTopics.valueStream().map(item -> item.path("topicId").asString()).toList())
                .containsExactly(topic.path("topicId").asString());
        Map<String, Object> activity = jdbcTemplate.queryForMap(TOPIC_ACTIVITY_SQL, topic.path("topicId").asString(), "TOPIC_INITIALIZED");
        assertThat(activity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", OWNER_CONNECTION_SESSION_INFO_ID)
                .containsEntry("new_state", "Frontend");
        awaitCallLog("create_topic", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
        awaitCallLog("list_topics", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_mention_add.sql")
    void should_write_mentions_in_the_documented_form_read_them_back_and_notify() {
        String token = ownerToken(OWNER_SCOPES);
        String mention = McpMentionDescriptions.MENTION_HTML.replace("ACCOUNT_ID", MENTIONED_ACCOUNT_ID);
        String createTaskArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "projectId", PROJECT_ID,
                "title", "Review the release", "description", "<p>For " + mention + "</p>"));

        JsonNode created = postWithToken(token, toolCall("create_task", createTaskArguments)).getResponseBody();
        String taskId = created.at("/result/structuredContent/task/taskId").asString();
        String commentArguments = jsonMapper.writeValueAsString(Map.of("taskId", taskId, "comment", "Ready, " + mention));
        postWithToken(token, toolCall("add_task_comment", commentArguments));
        JsonNode comments = postWithToken(token, toolCall("list_task_comments", "{\"taskId\":\"" + taskId + "\"}")).getResponseBody();

        String commentBody = comments.at("/result/structuredContent/items/0/body").asString();
        List<String> notificationTitles = jdbcTemplate.queryForList(NOTIFICATION_TITLES_SQL, String.class, MENTIONED_ACCOUNT_ID);
        assertThat(commentBody).contains("data-type=\"mention\"", "data-account-id=\"" + MENTIONED_ACCOUNT_ID + "\"");
        assertThat(notificationTitles).containsExactlyInAnyOrder("owner mentioned you in a task description", "owner mentioned you in a comment");
        awaitCallLog("create_task", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
        awaitCallLog("add_task_comment", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
        awaitCallLog("list_task_comments", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_mention_add.sql")
    void should_keep_a_mention_in_a_note_written_by_an_agent_and_save_it_as_pending() {
        String token = ownerToken(OWNER_SCOPES);
        String mention = McpMentionDescriptions.MENTION_HTML.replace("ACCOUNT_ID", MENTIONED_ACCOUNT_ID);
        String createNoteArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "title", "Release plan", "body", "<p>Ask " + mention + "</p>"));

        JsonNode created = postWithToken(token, toolCall("create_note", createNoteArguments)).getResponseBody();
        String noteId = created.at("/result/structuredContent/edit/noteId").asString();
        String getNoteArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "noteId", noteId));
        JsonNode read = postWithToken(token, toolCall("get_note", getNoteArguments)).getResponseBody();

        String noteBody = read.at("/result/structuredContent/note/body").asString();
        List<Integer> mentionStates = jdbcTemplate.queryForList("SELECT notification_state FROM mention WHERE source_id = ?", Integer.class, noteId);
        assertThat(noteBody).isEqualTo("<p>Ask " + mention + "</p>");
        assertThat(mentionStates).containsExactly(MentionNotificationState.PENDING.getValue());
        awaitCallLog("create_note", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
        awaitCallLog("get_note", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_revert.sql")
    void should_change_many_tasks_with_each_batch_tool() {
        String token = ownerToken(OWNER_SCOPES);
        List<String> taskIds = List.of("it-task-first", "it-task-subtask");
        String statusArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "taskIds", taskIds, "workflowStatusId", "it-status-started"));
        String topicArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "taskIds", taskIds, "topicId", ""));
        String assigneeArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "taskIds", taskIds, "assignedTo", OWNER_ACCOUNT_ID));
        String datesArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "tasks", List.of(
                Map.of("taskId", "it-task-first", "startDate", "2026-12-08T09:00:00Z", "dueDate", "2026-12-10T17:00:00Z"),
                Map.of("taskId", "it-task-subtask", "startDate", "", "dueDate", "2026-12-11T17:00:00Z"))));

        List<JsonNode> results = List.of(
                postWithToken(token, toolCall("batch_set_task_status", statusArguments)).getResponseBody(),
                postWithToken(token, toolCall("batch_set_task_topic", topicArguments)).getResponseBody(),
                postWithToken(token, toolCall("batch_set_task_assignee", assigneeArguments)).getResponseBody(),
                postWithToken(token, toolCall("batch_set_task_dates", datesArguments)).getResponseBody());

        List<Map<String, Object>> tasks = jdbcTemplate.queryForList(BATCH_CHANGED_TASKS_SQL);
        jdbcTemplate.update("delete from task_subscription where task_id in ('it-task-first', 'it-task-subtask')");
        assertThat(results).allSatisfy(result -> {
            assertThat(result.at("/result/isError").asBoolean()).isFalse();
            assertThat(result.at("/result/structuredContent/taskCount").asInt()).isEqualTo(2);
            assertThat(result.at("/result/structuredContent/ok").asBoolean()).isTrue();
        });
        assertThat(tasks).hasSize(2).allSatisfy(task -> assertThat(task)
                .containsEntry("workflow_status_id", "it-status-started")
                .containsEntry("topic_id", null)
                .containsEntry("assigned_to", OWNER_ACCOUNT_ID));
        assertThat(tasks).extracting(task -> ((Number) task.get("due_day")).intValue()).containsExactly(10, 11);
        assertThat(tasks.getLast()).containsEntry("assigned_date", null);
        List.of("batch_set_task_status", "batch_set_task_topic", "batch_set_task_assignee", "batch_set_task_dates")
                .forEach(toolName -> awaitCallLog(toolName, McpToolCallStatus.OK, OWNER_ACCOUNT_ID));
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_revert.sql")
    void should_change_no_task_and_tell_the_reason_when_one_task_of_a_batch_is_refused() {
        String token = ownerToken(OWNER_SCOPES);
        String taskOfOtherProjectArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID,
                "taskIds", List.of("it-task-first", "it-task-hidden-child"), "workflowStatusId", "it-status-started"));
        String taskOfOtherWorkspaceArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID,
                "taskIds", List.of("it-task-first", "it-task-outsider"), "assignedTo", OWNER_ACCOUNT_ID));
        Map<String, String> datesOfFirstTask = Map.of("taskId", "it-task-first", "startDate", "", "dueDate", "");
        String sameTaskTwiceArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "tasks", List.of(datesOfFirstTask, datesOfFirstTask)));

        JsonNode otherProject = postWithToken(token, toolCall("batch_set_task_status", taskOfOtherProjectArguments)).getResponseBody();
        JsonNode otherWorkspace = postWithToken(token, toolCall("batch_set_task_assignee", taskOfOtherWorkspaceArguments)).getResponseBody();
        JsonNode sameTaskTwice = postWithToken(token, toolCall("batch_set_task_dates", sameTaskTwiceArguments)).getResponseBody();

        Map<String, Object> firstTask = jdbcTemplate.queryForMap("select workflow_status_id, assigned_to, due_date from task where task_id = 'it-task-first'");
        assertThat(List.of(otherProject, otherWorkspace, sameTaskTwice)).allSatisfy(result -> assertThat(result.at("/result/isError").asBoolean()).isTrue());
        assertThat(otherProject.at("/result/content/0/text").asString()).contains("This workflow status is not in the project of the task.");
        assertThat(otherWorkspace.at("/result/content/0/text").asString()).contains("No such record.");
        assertThat(sameTaskTwice.at("/result/content/0/text").asString()).contains("Each task can be in the list only once.");
        assertThat(firstTask)
                .containsEntry("workflow_status_id", "it-status-backlog")
                .containsEntry("assigned_to", MEMBER_ACCOUNT_ID);
        assertThat(firstTask.get("due_date")).isNotNull();
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_duplicate_revert.sql", "classpath:sql/task_revert.sql"})
    void should_create_a_task_with_checklists_and_duplicate_it() {
        String token = ownerToken(OWNER_SCOPES);
        String createArguments = jsonMapper.writeValueAsString(Map.of("workspaceId", WORKSPACE_ID, "projectId", "it-project", "title", "Prepare the release",
                "checklists", List.of(Map.of("title", "Before release", "itemLabels", List.of("Write docs", "Run tests")))));

        JsonNode created = postWithToken(token, toolCall("create_task", createArguments)).getResponseBody();
        String createdTaskId = created.at("/result/structuredContent/task/taskId").asString();
        String duplicateArguments = jsonMapper.writeValueAsString(Map.of("taskId", createdTaskId));
        JsonNode duplicated = postWithToken(token, toolCall("duplicate_task", duplicateArguments)).getResponseBody();

        JsonNode duplicatedTask = duplicated.at("/result/structuredContent/task");
        assertThat(created.at("/result/isError").asBoolean()).isFalse();
        assertThat(duplicated.at("/result/isError").asBoolean()).isFalse();
        assertThat(duplicatedTask.at("/taskId").asString()).isNotEqualTo(createdTaskId);
        assertThat(duplicatedTask.at("/duplicatedFromTaskId").asString()).isEqualTo(createdTaskId);
        assertThat(duplicatedTask.at("/duplicatedFromTaskTitle").asString()).isEqualTo("Prepare the release");
        assertThat(duplicatedTask.at("/checklists/0/title").asString()).isEqualTo("Before release");
        assertThat(duplicatedTask.at("/checklists/0/items/0/label").asString()).isEqualTo("Write docs");
        assertThat(duplicatedTask.at("/checklists/0/items/1/label").asString()).isEqualTo("Run tests");
        awaitCallLog("duplicate_task", McpToolCallStatus.OK, OWNER_ACCOUNT_ID);
    }

    @Test
    void should_return_tool_error_when_a_required_argument_is_missing() {
        String token = ownerToken(OWNER_SCOPES);
        String body = toolCall("create_topic", "{\"workspaceId\":\"" + WORKSPACE_ID + "\",\"name\":\"Frontend\",\"tag\":\"FE\"}");

        EntityExchangeResult<JsonNode> result = postWithToken(token, body);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode callResult = result.getResponseBody().at("/result");
        assertThat(callResult.path("isError").asBoolean()).isTrue();
        assertThat(callResult.at("/content/0/text").asString()).contains("projectId");
        awaitCallLog("create_topic", McpToolCallStatus.TOOL_ERROR, OWNER_ACCOUNT_ID);
    }

    @Test
    void should_return_tool_error_when_token_owner_is_not_in_the_workspace() {
        String token = oauthTokenHelper.generateAccessToken(OUTSIDER_ACCOUNT_ID, OUTSIDER_CONNECTION_ID, CLIENT_ID,
                Set.of("workspace:read", "tasks:read"), inOneHour());
        String body = toolCall("list_workflow_statuses", "{\"projectId\":\"" + PROJECT_ID + "\"}");

        EntityExchangeResult<JsonNode> result = postWithToken(token, body);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode callResult = result.getResponseBody().at("/result");
        assertThat(callResult.path("isError").asBoolean()).isTrue();
        assertThat(callResult.at("/content/0/text").asString()).isEqualTo("You do not have access to that resource in this workspace.");
        awaitCallLog("list_workflow_statuses", OUTSIDER_ACCOUNT_ID);
    }

    @Test
    void should_accept_notification_without_response_body() {
        String token = ownerToken(OWNER_SCOPES);

        EntityExchangeResult<Void> result = postWithTokenExpectingNoBody(token, "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(result.getResponseBody()).isNull();
    }

    @Test
    void should_return_method_not_allowed_with_allowed_methods_on_get() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(MCP_URL)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(result.getResponseHeaders().getFirst(HttpHeaders.ALLOW)).isEqualTo("POST, DELETE");
    }

    @Test
    void should_return_no_content_on_delete() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(MCP_URL)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    private String ownerToken(Set<String> scopes) {
        return oauthTokenHelper.generateAccessToken(OWNER_ACCOUNT_ID, OWNER_CONNECTION_ID, CLIENT_ID, scopes, inOneHour());
    }

    private Date inOneHour() {
        return Date.from(Instant.now().plus(Duration.ofHours(1)));
    }

    private String toolCall(String toolName, String arguments) {
        return "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"" + toolName + "\",\"arguments\":" + arguments + "}}";
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = buildGuestHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private EntityExchangeResult<JsonNode> postWithToken(String token, String body) {
        return restTestClient.post()
                .uri(MCP_URL)
                .headers(headers -> headers.addAll(bearerHeaders(token)))
                .body(jsonMapper.readTree(body))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<Void> postWithTokenExpectingNoBody(String token, String body) {
        return restTestClient.post()
                .uri(MCP_URL)
                .headers(headers -> headers.addAll(bearerHeaders(token)))
                .body(jsonMapper.readTree(body))
                .exchange()
                .expectBody(Void.class)
                .returnResult();
    }

    private void awaitCallLog(String toolName, String accountId) {
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<McpToolCallLog> logs = mcpToolCallLogRepository.findAll();
            assertThat(logs)
                    .extracting(McpToolCallLog::getToolName, McpToolCallLog::getAccountId)
                    .contains(tuple(toolName, accountId));
        });
    }

    private void awaitCallLog(String toolName, McpToolCallStatus status, String accountId) {
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<McpToolCallLog> logs = mcpToolCallLogRepository.findAll();
            assertThat(logs)
                    .extracting(McpToolCallLog::getToolName, McpToolCallLog::getCallStatus, McpToolCallLog::getAccountId)
                    .contains(tuple(toolName, status, accountId));
        });
    }
}

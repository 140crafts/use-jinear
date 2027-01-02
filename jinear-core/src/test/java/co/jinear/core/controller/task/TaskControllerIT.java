package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.request.task.TaskInitializeChecklistRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskControllerIT extends BaseIT {

    private static final String TASK_BASE_URL = "/v1/task";
    private static final String TASK_BY_TAG_URL = "/v1/task/from-workspace/{workspaceName}/{taskTag}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String PROJECT_ID = "it-project";
    private static final String HIDDEN_PROJECT_ID = "it-task-project-hidden";
    private static final String PRIVATE_PROJECT_ID = "it-task-project-private";
    private static final String TOPIC_ID = "it-task-topic";
    private static final String TOPIC_OF_PRIVATE_PROJECT_ID = "it-task-topic-private";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String BACKLOG_STATUS_ID = "it-status-backlog";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String ASSIGNED_DATE_AFTER_DUE_DATE_ERROR_CODE = "18001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_task_with_next_project_and_topic_tag_numbers_when_account_is_project_member() {
        ZonedDateTime assignedDate = ZonedDateTime.parse("2026-12-10T09:00:00Z");
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-12-12T17:00:00Z");
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTopicId(TOPIC_ID);
        request.setTitle("Prepare the demo");
        request.setDescription("<p>Show the board</p>");
        request.setAssignedTo(OWNER_ACCOUNT_ID);
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);
        request.setHasPreciseAssignedDate(true);
        request.setHasPreciseDueDate(false);

        EntityExchangeResult<TaskResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getTaskId()).isNotBlank();
        assertThat(taskDto.getTitle()).isEqualTo("Prepare the demo");
        assertThat(taskDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskDto.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(taskDto.getProjectTagNo()).isEqualTo(6);
        assertThat(taskDto.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(taskDto.getTopicTagNo()).isEqualTo(2);
        assertThat(taskDto.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(taskDto.getAssignedTo()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(taskDto.getAssignedDate().toInstant()).isEqualTo(assignedDate.toInstant());
        assertThat(taskDto.getDueDate().toInstant()).isEqualTo(dueDate.toInstant());
        assertThat(taskDto.getHasPreciseAssignedDate()).isTrue();
        assertThat(taskDto.getHasPreciseDueDate()).isFalse();
        assertThat(taskDto.getWorkflowStatusId()).isEqualTo(BACKLOG_STATUS_ID);
        assertThat(taskDto.getDescription().getValue()).isEqualTo("<p>Show the board</p>");
        String taskId = taskDto.getTaskId();
        List<String> subscribedAccountIds = jdbcTemplate.queryForList("select account_id from task_subscription where task_id = ? and passive_id is null", String.class, taskId);
        assertThat(subscribedAccountIds).containsExactlyInAnyOrder(MEMBER_ACCOUNT_ID, OWNER_ACCOUNT_ID);
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<String> activityTypes = jdbcTemplate.queryForList("select activity_type from workspace_activity where task_id = ?", String.class, taskId);
            assertThat(activityTypes).containsExactly("TASK_INITIALIZED");
        });
    }

    @Test
    void should_initialize_task_with_checklists_in_the_given_order() {
        TaskInitializeChecklistRequest checklistWithItems = new TaskInitializeChecklistRequest();
        checklistWithItems.setTitle("Before release");
        checklistWithItems.setItemLabels(List.of("Write docs", "Run tests"));
        TaskInitializeChecklistRequest checklistWithoutItems = new TaskInitializeChecklistRequest();
        checklistWithoutItems.setTitle("After release");
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Prepare the release");
        request.setChecklists(List.of(checklistWithItems, checklistWithoutItems));

        EntityExchangeResult<TaskResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        TaskDto taskDto = result.getResponseBody().getTaskDto();
        List<String> checklistTitles = jdbcTemplate.queryForList("select title from checklist where task_id = ? order by idate", String.class, taskDto.getTaskId());
        List<String> itemLabels = jdbcTemplate.queryForList("select item.label from checklist_item item join checklist on checklist.checklist_id = item.checklist_id where checklist.task_id = ? order by item.idate", String.class, taskDto.getTaskId());
        jdbcTemplate.update("delete from checklist_item where checklist_id in (select checklist_id from checklist where task_id = ?)", taskDto.getTaskId());
        jdbcTemplate.update("delete from checklist where task_id = ?", taskDto.getTaskId());
        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(checklistTitles).containsExactly("Before release", "After release");
        assertThat(itemLabels).containsExactly("Write docs", "Run tests");
        assertThat(taskDto.getDuplicatedFromTask()).isNull();
    }

    @Test
    void should_initialize_subtask_related_to_its_parent() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Collect the commits");
        request.setSubTaskOf(FIRST_TASK_ID);

        EntityExchangeResult<TaskResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getRelations())
                .singleElement()
                .satisfies(relation -> {
                    assertThat(relation.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
                    assertThat(relation.getTaskId()).isEqualTo(taskDto.getTaskId());
                    assertThat(relation.getRelatedTaskId()).isEqualTo(FIRST_TASK_ID);
                    assertThat(relation.getRelatedTask().getTitle()).isEqualTo("Write release notes");
                });
        String taskId = taskDto.getTaskId();
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<String> activityTypes = jdbcTemplate.queryForList("select activity_type from workspace_activity where task_id = ?", String.class, taskId);
            assertThat(activityTypes).containsExactlyInAnyOrder("TASK_INITIALIZED", "RELATION_INITIALIZED");
        });
    }

    @Test
    void should_refuse_task_initialization_when_account_is_not_in_workspace() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countTasksWithTitle("Plan the sprint")).isZero();
    }

    @Test
    void should_refuse_task_initialization_when_account_is_not_in_project() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PRIVATE_PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(countTasksWithTitle("Plan the sprint")).isZero();
    }

    @Test
    void should_refuse_task_initialization_without_session() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PROJECT_ID);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_task_initialization_when_title_is_blank() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PROJECT_ID);
        request.setTitle(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_task_initialization_when_assigned_date_is_after_due_date() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PROJECT_ID);
        request.setAssignedDate(ZonedDateTime.parse("2026-12-12T09:00:00Z"));
        request.setDueDate(ZonedDateTime.parse("2026-12-10T09:00:00Z"));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ASSIGNED_DATE_AFTER_DUE_DATE_ERROR_CODE);
        assertThat(countTasksWithTitle("Plan the sprint")).isZero();
    }

    @Test
    void should_refuse_subtask_initialization_when_parent_is_hidden_from_account() {
        TaskInitializeRequest request = buildTaskInitializeRequest(HIDDEN_PROJECT_ID);
        request.setSubTaskOf(HIDDEN_CHILD_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(countTasksWithTitle("Plan the sprint")).isZero();
    }

    @Test
    void should_refuse_task_initialization_when_topic_is_in_another_project() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PROJECT_ID);
        request.setTopicId(TOPIC_OF_PRIVATE_PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
        assertThat(countTasksWithTitle("Plan the sprint")).isZero();
    }

    @Test
    void should_refuse_task_initialization_when_assignee_is_not_in_workspace() {
        TaskInitializeRequest request = buildTaskInitializeRequest(PROJECT_ID);
        request.setAssignedTo(OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countTasksWithTitle("Plan the sprint")).isZero();
    }

    @Test
    void should_retrieve_task_by_workspace_name_and_project_tag() {
        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "jit-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getTaskId()).isEqualTo(FIRST_TASK_ID);
        assertThat(taskDto.getTitle()).isEqualTo("Write release notes");
        assertThat(taskDto.getProjectTagNo()).isEqualTo(1);
        assertThat(taskDto.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(taskDto.getTopic().getTag()).isEqualTo("api");
        assertThat(taskDto.getOwnerId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(taskDto.getAssignedTo()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(taskDto.getWorkflowStatus().getName()).isEqualTo("Backlog");
        assertThat(taskDto.getRelatedIn())
                .singleElement()
                .satisfies(relation -> {
                    assertThat(relation.getTaskRelationId()).isEqualTo("it-task-relation-subtask");
                    assertThat(relation.getTaskId()).isEqualTo("it-task-subtask");
                    assertThat(relation.getTask().getTitle()).isEqualTo("Draft changelog");
                });
    }

    @Test
    void should_return_name_of_connected_client_that_created_task() {
        insertTaskCreatedActivityOfFirstTaskPerformedInSession("OAUTH_CONNECTION", "Claude");

        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "jit-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getViaClientName()).isEqualTo("Claude");
    }

    @Test
    void should_return_no_client_name_when_task_was_created_in_browser_session() {
        insertTaskCreatedActivityOfFirstTaskPerformedInSession("PASSWORD_MAIL", null);

        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "jit-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getViaClientName()).isNull();
    }

    @Test
    void should_mask_related_task_that_is_hidden_from_project_member() {
        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "hid-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getTaskId()).isEqualTo("it-task-hidden-parent");
        assertThat(taskDto.getRelatedIn())
                .singleElement()
                .satisfies(maskedRelation -> {
                    assertThat(maskedRelation.getTaskRelationId()).isEqualTo("it-task-relation-hidden");
                    assertThat(maskedRelation.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
                    assertThat(maskedRelation.getTaskId()).isNull();
                    assertThat(maskedRelation.getTask()).isNull();
                });
    }

    @Test
    void should_show_related_task_to_project_admin() {
        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "hid-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getRelatedIn())
                .singleElement()
                .satisfies(relation -> {
                    assertThat(relation.getTaskId()).isEqualTo(HIDDEN_CHILD_TASK_ID);
                    assertThat(relation.getTask().getTitle()).isEqualTo("Secret of owner");
                });
    }

    @Test
    void should_refuse_task_retrieval_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "hid-2")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_task_retrieval_when_account_is_not_in_project() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "prv-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_task_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "jit-1")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_task_is_deleted() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "jit-5")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_task_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, "jit-1")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private TaskInitializeRequest buildTaskInitializeRequest(String projectId) {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(projectId);
        request.setTitle("Plan the sprint");
        return request;
    }

    private Integer countTasksWithTitle(String title) {
        return jdbcTemplate.queryForObject("select count(*) from task where title = ?", Integer.class, title);
    }

    private void insertTaskCreatedActivityOfFirstTaskPerformedInSession(String provider, String clientName) {
        jdbcTemplate.update("INSERT INTO session_info (session_info_id, account_id, provider, client_name, idate) VALUES ('it-task-session', ?, ?, ?, CURRENT_TIMESTAMP)", OWNER_ACCOUNT_ID, provider, clientName);
        jdbcTemplate.update("INSERT INTO workspace_activity (workspace_activity_id, workspace_id, project_id, task_id, activity_type, performed_by, performed_by_session_id, idate) VALUES ('it-task-activity-created', ?, ?, ?, 'TASK_INITIALIZED', ?, 'it-task-session', CURRENT_TIMESTAMP)", WORKSPACE_ID, PROJECT_ID, FIRST_TASK_ID, OWNER_ACCOUNT_ID);
    }
}

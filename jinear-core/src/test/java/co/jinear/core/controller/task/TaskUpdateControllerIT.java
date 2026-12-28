package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskCollaboratorUpdateRequest;
import co.jinear.core.model.request.task.TaskDateUpdateRequest;
import co.jinear.core.model.request.task.TaskUpdateDescriptionRequest;
import co.jinear.core.model.request.task.TaskUpdateTitleRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskUpdateControllerIT extends BaseIT {

    private static final String TASK_UPDATE_BASE_URL = "/v1/task/update/{taskId}";
    private static final String TASK_BY_TAG_URL = "/v1/task/from-workspace/{workspaceName}/{taskTag}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String SECOND_TASK_ID = "it-task-second";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String DUE_DATE_NOT_FUTURE_ERROR_CODE = "18202";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_update_task_title() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("Write the release post");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/title", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        TaskDto taskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-1");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(taskDto.getTitle()).isEqualTo("Write the release post");
        Map<String, Object> activity = jdbcTemplate.queryForMap("select old_state, new_state, performed_by from workspace_activity where task_id = ? and activity_type = 'EDIT_TASK_TITLE'", FIRST_TASK_ID);
        assertThat(activity).containsEntry("old_state", "Write release notes");
        assertThat(activity).containsEntry("new_state", "Write the release post");
        assertThat(activity).containsEntry("performed_by", MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_title_update_when_title_is_missing() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/title", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_title_update_when_task_is_hidden_from_project_member() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("Not a secret anymore");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/title", HIDDEN_CHILD_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveTitle(HIDDEN_CHILD_TASK_ID)).isEqualTo("Secret of owner");
    }

    @Test
    void should_refuse_title_update_when_account_is_not_in_workspace() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("Taken over");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/title", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(retrieveTitle(FIRST_TASK_ID)).isEqualTo("Write release notes");
    }

    @Test
    void should_return_not_found_when_updated_task_is_deleted() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("Back from the dead");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/title", "it-task-deleted")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_title_update_without_session() {
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle("Anonymous");

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/title", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_initialize_task_description_when_task_has_none() {
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription("<p>First draft</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/description", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        TaskDto taskDto = retrieveTaskByTag(MEMBER_ACCOUNT_ID, "jit-1");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(taskDto.getDescription().getValue()).isEqualTo("<p>First draft</p>");
        Integer activeDescriptionCount = jdbcTemplate.queryForObject("select count(*) from rich_text where related_object_id = ? and passive_id is null", Integer.class, FIRST_TASK_ID);
        assertThat(activeDescriptionCount).isEqualTo(1);
        List<String> activityTypes = jdbcTemplate.queryForList("select activity_type from workspace_activity where task_id = ?", String.class, FIRST_TASK_ID);
        assertThat(activityTypes).containsExactly("EDIT_TASK_DESC");
    }

    @Test
    void should_refuse_description_update_when_task_is_hidden_from_project_member() {
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription("<p>Leaked</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/description", HIDDEN_CHILD_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer descriptionCount = jdbcTemplate.queryForObject("select count(*) from rich_text where related_object_id = ?", Integer.class, HIDDEN_CHILD_TASK_ID);
        assertThat(descriptionCount).isZero();
    }

    @Test
    void should_update_task_dates() {
        ZonedDateTime assignedDate = ZonedDateTime.parse("2026-12-14T08:00:00Z");
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-12-18T16:30:00Z");
        TaskDateUpdateRequest request = new TaskDateUpdateRequest();
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);
        request.setHasPreciseAssignedDate(true);
        request.setHasPreciseDueDate(true);

        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/dates", SECOND_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-2");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getAssignedDate().toInstant()).isEqualTo(assignedDate.toInstant());
        assertThat(taskDto.getDueDate().toInstant()).isEqualTo(dueDate.toInstant());
        assertThat(storedTaskDto.getAssignedDate().toInstant()).isEqualTo(assignedDate.toInstant());
        assertThat(storedTaskDto.getDueDate().toInstant()).isEqualTo(dueDate.toInstant());
        assertThat(storedTaskDto.getHasPreciseAssignedDate()).isTrue();
        assertThat(storedTaskDto.getHasPreciseDueDate()).isTrue();
        List<String> activityTypes = jdbcTemplate.queryForList("select activity_type from workspace_activity where task_id = ?", String.class, SECOND_TASK_ID);
        assertThat(activityTypes).containsExactlyInAnyOrder("TASK_CHANGE_ASSIGNED_DATE", "TASK_CHANGE_DUE_DATE");
    }

    @Test
    void should_clear_task_dates() {
        TaskDateUpdateRequest request = new TaskDateUpdateRequest();

        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/dates", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-1");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(storedTaskDto.getAssignedDate()).isNull();
        assertThat(storedTaskDto.getDueDate()).isNull();
    }

    @Test
    void should_refuse_dates_update_when_assigned_date_is_after_due_date_on_another_day() {
        TaskDateUpdateRequest request = new TaskDateUpdateRequest();
        request.setAssignedDate(ZonedDateTime.parse("2026-12-18T08:00:00Z"));
        request.setDueDate(ZonedDateTime.parse("2026-12-14T08:00:00Z"));
        request.setHasPreciseDueDate(true);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/dates", SECOND_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(DUE_DATE_NOT_FUTURE_ERROR_CODE);
        TaskDto storedTaskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-2");
        assertThat(storedTaskDto.getAssignedDate()).isNull();
    }

    @Test
    void should_update_task_assignee_and_subscribe_the_new_assignee() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(OWNER_ACCOUNT_ID);

        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/assignee", SECOND_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(MEMBER_ACCOUNT_ID, "jit-2");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getAssignedTo()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(storedTaskDto.getAssignedTo()).isEqualTo(OWNER_ACCOUNT_ID);
        List<String> subscribedAccountIds = jdbcTemplate.queryForList("select account_id from task_subscription where task_id = ? and passive_id is null", String.class, SECOND_TASK_ID);
        assertThat(subscribedAccountIds).containsExactly(OWNER_ACCOUNT_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap("select old_state, new_state from workspace_activity where task_id = ? and activity_type = 'TASK_CHANGE_ASSIGNEE'", SECOND_TASK_ID);
        assertThat(activity).containsEntry("old_state", null);
        assertThat(activity).containsEntry("new_state", OWNER_ACCOUNT_ID);
    }

    @Test
    void should_unassign_task_when_assignee_is_missing() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();

        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/assignee", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-1");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(storedTaskDto.getAssignedTo()).isNull();
    }

    @Test
    void should_refuse_assignee_update_when_assignee_is_not_in_workspace() {
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/assignee", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        TaskDto storedTaskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-1");
        assertThat(storedTaskDto.getAssignedTo()).isEqualTo(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_update_task_collaborators() {
        TaskCollaboratorUpdateRequest request = new TaskCollaboratorUpdateRequest();
        request.setCollaboratorIds(List.of(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID));

        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/collaborators", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(OWNER_ACCOUNT_ID, "jit-1");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getTaskCollaborators())
                .extracting(TaskCollaboratorDto::getAccountId)
                .containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(storedTaskDto.getTaskCollaborators())
                .extracting(TaskCollaboratorDto::getAccountId)
                .containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        List<String> activityTypes = jdbcTemplate.queryForList("select activity_type from workspace_activity where task_id = ?", String.class, FIRST_TASK_ID);
        assertThat(activityTypes).containsExactly("TASK_CHANGE_COLLABORATOR_LIST");
    }

    @Test
    void should_replace_task_collaborators_with_the_new_list() {
        TaskCollaboratorUpdateRequest firstRequest = new TaskCollaboratorUpdateRequest();
        firstRequest.setCollaboratorIds(List.of(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID));
        TaskCollaboratorUpdateRequest secondRequest = new TaskCollaboratorUpdateRequest();
        secondRequest.setCollaboratorIds(List.of(MEMBER_ACCOUNT_ID));

        restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/collaborators", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(firstRequest)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/collaborators", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(secondRequest)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskDto().getTaskCollaborators())
                .extracting(TaskCollaboratorDto::getAccountId)
                .containsExactly(MEMBER_ACCOUNT_ID);
        Integer activeCollaboratorCount = jdbcTemplate.queryForObject("select count(*) from task_collaborator where task_id = ? and passive_id is null", Integer.class, FIRST_TASK_ID);
        assertThat(activeCollaboratorCount).isEqualTo(1);
    }

    @Test
    void should_refuse_collaborators_update_when_a_collaborator_is_not_in_workspace() {
        TaskCollaboratorUpdateRequest request = new TaskCollaboratorUpdateRequest();
        request.setCollaboratorIds(List.of(MEMBER_ACCOUNT_ID, OUTSIDER_ACCOUNT_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_UPDATE_BASE_URL + "/collaborators", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        Integer collaboratorCount = jdbcTemplate.queryForObject("select count(*) from task_collaborator where task_id = ?", Integer.class, FIRST_TASK_ID);
        assertThat(collaboratorCount).isZero();
    }

    private TaskDto retrieveTaskByTag(String accountId, String taskTag) {
        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, taskTag)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        return result.getResponseBody().getTaskDto();
    }

    private String retrieveTitle(String taskId) {
        return jdbcTemplate.queryForObject("select title from task where task_id = ?", String.class, taskId);
    }
}

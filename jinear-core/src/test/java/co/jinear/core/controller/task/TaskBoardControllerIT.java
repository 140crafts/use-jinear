package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.request.task.TaskBoardInitializeRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateColorRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateDueDateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateStateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateTitleRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskBoardResponse;
import co.jinear.core.model.response.task.TaskBoardRetrieveResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_board_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_board_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskBoardControllerIT extends BaseIT {

    private static final String TASK_BOARD_BASE_URL = "/v1/task-board";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String SPRINT_BOARD_ID = "it-board-sprint";
    private static final String DELETED_BOARD_ID = "it-board-deleted";
    private static final String INVALID_COLOR_ERROR_CODE = "006";
    private static final String TASK_BOARD_ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, related_object_id, old_state, new_state from workspace_activity where board_id = ? and activity_type = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_task_board_when_account_is_project_member() {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Sprint Two");
        request.setColor("F76707");

        EntityExchangeResult<TaskBoardResponse> result = restTestClient.post()
                .uri(TASK_BOARD_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskBoardResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String taskBoardId = result.getResponseBody().getTaskBoardDto().getTaskBoardId();
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(taskBoardId);
        assertThat(persistedTaskBoardDto.getTitle()).isEqualTo("Sprint Two");
        assertThat(persistedTaskBoardDto.getColor()).isEqualTo("F76707");
        assertThat(persistedTaskBoardDto.getState()).isEqualTo(TaskBoardStateType.OPEN);
        assertThat(persistedTaskBoardDto.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(persistedTaskBoardDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(persistedTaskBoardDto.getProjectId()).isEqualTo(PROJECT_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(TASK_BOARD_ACTIVITY_SQL, taskBoardId, "TASK_BOARD_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("related_object_id", taskBoardId)
                .containsEntry("new_state", "Sprint Two");
    }

    @Test
    void should_refuse_task_board_initialization_when_color_is_not_hex() {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Sprint Two");
        request.setColor("GGGGGG");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_COLOR_ERROR_CODE);
    }

    @Test
    void should_refuse_task_board_initialization_when_title_is_blank() {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_task_board_initialization_when_account_is_not_project_member() {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Sprint Two");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_task_board_initialization_without_session() {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setTitle("Sprint Two");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TASK_BOARD_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_task_board_title() {
        TaskBoardUpdateTitleRequest request = new TaskBoardUpdateTitleRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setTitle("Sprint One Renamed");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/title")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getTitle()).isEqualTo("Sprint One Renamed");
        Map<String, Object> activity = jdbcTemplate.queryForMap(TASK_BOARD_ACTIVITY_SQL, SPRINT_BOARD_ID, "TASK_BOARD_TITLE_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", "Sprint One")
                .containsEntry("new_state", "Sprint One Renamed");
    }

    @Test
    void should_refuse_task_board_title_update_when_account_is_not_project_member() {
        TaskBoardUpdateTitleRequest request = new TaskBoardUpdateTitleRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setTitle("Hijacked");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/title")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getTitle()).isEqualTo("Sprint One");
    }

    @Test
    void should_refuse_task_board_title_update_when_board_is_deleted() {
        TaskBoardUpdateTitleRequest request = new TaskBoardUpdateTitleRequest();
        request.setTaskBoardId(DELETED_BOARD_ID);
        request.setTitle("Revived");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/title")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_update_task_board_due_date() {
        ZonedDateTime dueDate = ZonedDateTime.of(2026, 3, 15, 17, 0, 0, 0, ZoneOffset.UTC);
        TaskBoardUpdateDueDateRequest request = new TaskBoardUpdateDueDateRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setDueDate(dueDate);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/due-date")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getDueDate().toInstant()).isEqualTo(dueDate.toInstant());
        Map<String, Object> activity = jdbcTemplate.queryForMap(TASK_BOARD_ACTIVITY_SQL, SPRINT_BOARD_ID, "TASK_BOARD_DUE_DATE_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "2026-03-15T17:00:00Z");
    }

    @Test
    void should_update_task_board_state_to_closed() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setState(TaskBoardStateType.CLOSED);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/state")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getState()).isEqualTo(TaskBoardStateType.CLOSED);
        Map<String, Object> activity = jdbcTemplate.queryForMap(TASK_BOARD_ACTIVITY_SQL, SPRINT_BOARD_ID, "TASK_BOARD_STATE_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "OPEN")
                .containsEntry("new_state", "CLOSED");
    }

    @Test
    void should_refuse_task_board_state_update_without_state() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/state")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_task_board_state_update_when_account_is_not_project_member() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setState(TaskBoardStateType.CLOSED);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/state")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_task_board_state_update_when_account_is_only_project_member() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setState(TaskBoardStateType.CLOSED);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/state")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getState()).isEqualTo(TaskBoardStateType.OPEN);
    }

    @Test
    void should_refuse_task_board_color_update_when_account_is_only_project_member() {
        String colorBeforeUpdate = retrieveTaskBoard(SPRINT_BOARD_ID).getColor();
        TaskBoardUpdateColorRequest request = new TaskBoardUpdateColorRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setColor("37B24D");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/color")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getColor()).isEqualTo(colorBeforeUpdate);
    }

    @Test
    void should_update_task_board_color() {
        TaskBoardUpdateColorRequest request = new TaskBoardUpdateColorRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setColor("37B24D");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/color")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getColor()).isEqualTo("37B24D");
        Map<String, Object> activity = jdbcTemplate.queryForMap(TASK_BOARD_ACTIVITY_SQL, SPRINT_BOARD_ID, "TASK_BOARD_COLOR_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "1C7ED6")
                .containsEntry("new_state", "37B24D");
    }

    @Test
    void should_refuse_task_board_color_update_when_color_is_longer_than_six_characters() {
        TaskBoardUpdateColorRequest request = new TaskBoardUpdateColorRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setColor("37B24DD");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_BASE_URL + "/update/color")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        TaskBoardDto persistedTaskBoardDto = retrieveTaskBoard(SPRINT_BOARD_ID);
        assertThat(persistedTaskBoardDto.getColor()).isEqualTo("1C7ED6");
    }

    private TaskBoardDto retrieveTaskBoard(String taskBoardId) {
        EntityExchangeResult<TaskBoardRetrieveResponse> result = restTestClient.get()
                .uri(TASK_BOARD_BASE_URL + "/{taskBoardId}", taskBoardId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskBoardRetrieveResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody().getTaskBoardDto();
    }
}

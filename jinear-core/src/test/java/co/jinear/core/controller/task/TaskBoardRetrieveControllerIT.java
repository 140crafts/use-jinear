package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskBoardRetrieveResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_board_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_board_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskBoardRetrieveControllerIT extends BaseIT {

    private static final String TASK_BOARD_BASE_URL = "/v1/task-board";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String SPRINT_BOARD_ID = "it-board-sprint";
    private static final String DELETED_BOARD_ID = "it-board-deleted";

    @Test
    void should_retrieve_task_board_when_account_is_project_member() {
        EntityExchangeResult<TaskBoardRetrieveResponse> result = restTestClient.get()
                .uri(TASK_BOARD_BASE_URL + "/{taskBoardId}", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskBoardRetrieveResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskBoardDto taskBoardDto = result.getResponseBody().getTaskBoardDto();
        assertThat(taskBoardDto.getTaskBoardId()).isEqualTo(SPRINT_BOARD_ID);
        assertThat(taskBoardDto.getTitle()).isEqualTo("Sprint One");
        assertThat(taskBoardDto.getState()).isEqualTo(TaskBoardStateType.OPEN);
        assertThat(taskBoardDto.getColor()).isEqualTo("1C7ED6");
        assertThat(taskBoardDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskBoardDto.getProjectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    void should_refuse_task_board_retrieval_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_BASE_URL + "/{taskBoardId}", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_return_not_found_when_task_board_is_deleted() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_BASE_URL + "/{taskBoardId}", DELETED_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_task_board_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_BOARD_BASE_URL + "/{taskBoardId}", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}

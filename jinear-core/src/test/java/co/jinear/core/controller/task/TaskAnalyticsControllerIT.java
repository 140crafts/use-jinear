package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskAnalyticNumbersDto;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskNumbersResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskAnalyticsControllerIT extends BaseIT {

    private static final String TASK_ANALYTICS_URL = "/v1/task-analytics/{workspaceId}/project/{projectId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String PRIVATE_PROJECT_ID = "it-task-project-private";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";

    @Test
    void should_retrieve_task_numbers_of_project_without_deleted_tasks() {
        EntityExchangeResult<TaskNumbersResponse> result = restTestClient.get()
                .uri(TASK_ANALYTICS_URL, WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskNumbersResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskAnalyticNumbersDto taskAnalyticNumbersDto = result.getResponseBody().getTaskAnalyticNumbersDto();
        assertThat(taskAnalyticNumbersDto.getMissedDeadlineCount()).isEqualTo(1L);
        assertThat(taskAnalyticNumbersDto.getDeadlineComingUpCount()).isEqualTo(1L);
        assertThat(taskAnalyticNumbersDto.getTotalOpenTaskCount()).isEqualTo(3L);
        assertThat(taskAnalyticNumbersDto.getTotalClosedTaskCount()).isEqualTo(1L);
        assertThat(taskAnalyticNumbersDto.getTotalTaskCount()).isEqualTo(4L);
        assertThat(taskAnalyticNumbersDto.getStatusCounts()).containsExactlyInAnyOrderEntriesOf(Map.of(
                ProjectWorkflowStateGroup.BACKLOG, 2L,
                ProjectWorkflowStateGroup.STARTED, 1L,
                ProjectWorkflowStateGroup.COMPLETED, 1L));
    }

    @Test
    void should_retrieve_task_numbers_of_private_project_for_workspace_owner() {
        EntityExchangeResult<TaskNumbersResponse> result = restTestClient.get()
                .uri(TASK_ANALYTICS_URL, WORKSPACE_ID, PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskNumbersResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskAnalyticNumbersDto taskAnalyticNumbersDto = result.getResponseBody().getTaskAnalyticNumbersDto();
        assertThat(taskAnalyticNumbersDto.getTotalTaskCount()).isEqualTo(1L);
        assertThat(taskAnalyticNumbersDto.getStatusCounts()).containsExactlyInAnyOrderEntriesOf(Map.of(ProjectWorkflowStateGroup.BACKLOG, 1L));
    }

    @Test
    void should_refuse_task_numbers_retrieval_when_account_is_not_in_project() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_ANALYTICS_URL, WORKSPACE_ID, PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_task_numbers_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_ANALYTICS_URL, WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_task_numbers_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_ANALYTICS_URL, WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}

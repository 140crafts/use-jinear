package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskSearchControllerIT extends BaseIT {

    private static final String TASK_SEARCH_URL = "/v1/task/search/{workspaceId}";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NOT_VALID_ERROR_CODE = "003";

    @Test
    void should_refuse_task_search_when_query_is_blank() {
        TaskSearchRequest request = buildRequest(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_SEARCH_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_task_search_when_account_is_not_in_workspace() {
        TaskSearchRequest request = buildRequest("release");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_SEARCH_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_task_search_when_project_id_list_has_a_blank_element() {
        TaskSearchRequest request = buildRequest("release");
        request.setProjectIdList(List.of("it-project", " "));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_SEARCH_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_task_search_without_session() {
        TaskSearchRequest request = buildRequest("release");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TASK_SEARCH_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private TaskSearchRequest buildRequest(String query) {
        TaskSearchRequest request = new TaskSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setQuery(query);
        return request;
    }
}

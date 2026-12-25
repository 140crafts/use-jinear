package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_board_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_board_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskBoardListingControllerIT extends BaseIT {

    private static final String TASK_BOARD_LIST_BASE_URL = "/v1/task-board/list";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String SPRINT_BOARD_ID = "it-board-sprint";
    private static final String ROADMAP_BOARD_ID = "it-board-roadmap";
    private static final String CLOSED_BOARD_ID = "it-board-closed";
    private static final String DOCS_TASK_ID = "it-board-task-docs";
    private static final String FREE_TASK_ID = "it-board-task-free";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_list_active_task_boards_of_project_newest_first() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/{workspaceId}/project/{projectId}?page=0", WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> taskBoardIds = responseJson.read("$.data.content[*].taskBoardId");
        Integer totalElements = responseJson.read("$.data.totalElements");
        assertThat(taskBoardIds).containsExactly(CLOSED_BOARD_ID, ROADMAP_BOARD_ID, SPRINT_BOARD_ID);
        assertThat(totalElements).isEqualTo(3);
    }

    @Test
    void should_refuse_project_task_board_listing_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/{workspaceId}/project/{projectId}", WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_filter_task_boards_of_workspace_by_name_ignoring_case() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/{workspaceId}/filter?name={name}", WORKSPACE_ID, "sPRint")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> taskBoardIds = responseJson.read("$.data.content[*].taskBoardId");
        assertThat(taskBoardIds).containsExactly(CLOSED_BOARD_ID, SPRINT_BOARD_ID);
    }

    @Test
    void should_refuse_workspace_task_board_filter_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/{workspaceId}/filter?name={name}", WORKSPACE_ID, "sprint")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_filter_task_boards_of_project_by_name() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/{workspaceId}/project/{projectId}/filter?name={name}", WORKSPACE_ID, PROJECT_ID, "road")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> taskBoardIds = responseJson.read("$.data.content[*].taskBoardId");
        assertThat(taskBoardIds).containsExactly(ROADMAP_BOARD_ID);
    }

    @Test
    void should_refuse_project_task_board_filter_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/{workspaceId}/project/{projectId}/filter?name={name}", WORKSPACE_ID, PROJECT_ID, "road")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_return_boards_of_task_and_other_boards_as_recent_boards() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/related-with-task/{taskId}", DOCS_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> alreadyAddedBoardIds = responseJson.read("$.data.alreadyAddedBoards[*].taskBoardId");
        List<String> recentBoardIds = responseJson.read("$.data.recentBoards.content[*].taskBoardId");
        assertThat(alreadyAddedBoardIds).containsExactly(CLOSED_BOARD_ID, SPRINT_BOARD_ID);
        assertThat(recentBoardIds).containsExactly(ROADMAP_BOARD_ID);
    }

    @Test
    void should_filter_recent_boards_of_task_by_name() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/related-with-task/{taskId}?filterRecentsByName={name}", FREE_TASK_ID, "sprint")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> alreadyAddedBoardIds = responseJson.read("$.data.alreadyAddedBoards[*].taskBoardId");
        List<String> recentBoardIds = responseJson.read("$.data.recentBoards.content[*].taskBoardId");
        assertThat(alreadyAddedBoardIds).isEmpty();
        assertThat(recentBoardIds).containsExactly(CLOSED_BOARD_ID, SPRINT_BOARD_ID);
    }

    @Test
    void should_return_all_project_boards_as_recent_boards_when_task_is_on_no_board() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/related-with-task/{taskId}", FREE_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> recentBoardIds = responseJson.read("$.data.recentBoards.content[*].taskBoardId");
        assertThat(recentBoardIds).containsExactly(CLOSED_BOARD_ID, ROADMAP_BOARD_ID, SPRINT_BOARD_ID);
    }

    @Test
    void should_refuse_task_board_relation_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_BOARD_LIST_BASE_URL + "/related-with-task/{taskId}", DOCS_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    private DocumentContext readResponseJson(EntityExchangeResult<BaseResponse> result) {
        byte[] responseBodyContent = result.getResponseBodyContent();
        String responseBody = new String(responseBodyContent, StandardCharsets.UTF_8);
        return JsonPath.parse(responseBody);
    }
}

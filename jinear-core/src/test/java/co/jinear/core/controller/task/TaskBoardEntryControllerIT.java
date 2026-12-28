package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.task.TaskBoardEntryFilterRequest;
import co.jinear.core.model.request.task.TaskBoardEntryInitializeRequest;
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
class TaskBoardEntryControllerIT extends BaseIT {

    private static final String TASK_BOARD_ENTRY_BASE_URL = "/v1/task-board/entry";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String SPRINT_BOARD_ID = "it-board-sprint";
    private static final String CLOSED_BOARD_ID = "it-board-closed";
    private static final String DOCS_TASK_ID = "it-board-task-docs";
    private static final String API_TASK_ID = "it-board-task-api";
    private static final String RELEASE_TASK_ID = "it-board-task-release";
    private static final String FREE_TASK_ID = "it-board-task-free";
    private static final String DOCS_ENTRY_ID = "it-board-entry-docs";
    private static final String API_ENTRY_ID = "it-board-entry-api";
    private static final String RELEASE_ENTRY_ID = "it-board-entry-release";
    private static final String CLOSED_BOARD_ENTRY_ID = "it-board-entry-closed";
    private static final String STARTED_STATUS_ID = "it-status-started";
    private static final String ALREADY_EXISTS_ERROR_CODE = "005";
    private static final String BOARD_CLOSED_ERROR_CODE = "20001";
    private static final String ORDER_OUT_OF_RANGE_ERROR_CODE = "20002";

    @Test
    void should_add_task_to_end_of_task_board() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setTaskId(FREE_TASK_ID);
        List<String> expectedTaskIds = List.of(DOCS_TASK_ID, API_TASK_ID, RELEASE_TASK_ID, FREE_TASK_ID);
        List<Integer> expectedOrders = List.of(0, 1, 2, 3);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        List<Integer> orders = boardJson.read("$.data.content[*].order");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
        assertThat(orders).isEqualTo(expectedOrders);
    }

    @Test
    void should_refuse_adding_task_when_task_is_already_on_task_board() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setTaskId(DOCS_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ALREADY_EXISTS_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_task_when_task_board_is_closed() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId(CLOSED_BOARD_ID);
        request.setTaskId(FREE_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(BOARD_CLOSED_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_task_when_account_is_not_project_member() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);
        request.setTaskId(FREE_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_adding_task_without_task_id() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId(SPRINT_BOARD_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_remove_task_from_task_board_and_close_order_gap() {
        List<String> expectedTaskIds = List.of(DOCS_TASK_ID, RELEASE_TASK_ID);
        List<Integer> expectedOrders = List.of(0, 1);

        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}", API_ENTRY_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        List<Integer> orders = boardJson.read("$.data.content[*].order");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
        assertThat(orders).isEqualTo(expectedOrders);
    }

    @Test
    void should_refuse_removing_task_when_task_board_is_closed() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}", CLOSED_BOARD_ENTRY_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(BOARD_CLOSED_ERROR_CODE);
    }

    @Test
    void should_refuse_removing_task_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}", API_ENTRY_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        List<String> expectedTaskIds = List.of(DOCS_TASK_ID, API_TASK_ID, RELEASE_TASK_ID);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
    }

    @Test
    void should_return_not_found_when_removing_unknown_entry() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}", "it-board-entry-unknown")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_move_entry_to_top_of_task_board() {
        List<String> expectedTaskIds = List.of(RELEASE_TASK_ID, DOCS_TASK_ID, API_TASK_ID);
        List<Integer> expectedOrders = List.of(0, 1, 2);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-order?newOrder={newOrder}", RELEASE_ENTRY_ID, 0)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        List<Integer> orders = boardJson.read("$.data.content[*].order");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
        assertThat(orders).isEqualTo(expectedOrders);
    }

    @Test
    void should_move_entry_to_bottom_of_task_board() {
        List<String> expectedTaskIds = List.of(API_TASK_ID, RELEASE_TASK_ID, DOCS_TASK_ID);
        List<Integer> expectedOrders = List.of(0, 1, 2);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-order?newOrder={newOrder}", DOCS_ENTRY_ID, 2)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        List<Integer> orders = boardJson.read("$.data.content[*].order");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
        assertThat(orders).isEqualTo(expectedOrders);
    }

    @Test
    void should_refuse_order_change_when_new_order_is_after_last_order() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-order?newOrder={newOrder}", DOCS_ENTRY_ID, 3)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ORDER_OUT_OF_RANGE_ERROR_CODE);
    }

    @Test
    void should_refuse_order_change_when_new_order_is_negative() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-order?newOrder={newOrder}", DOCS_ENTRY_ID, -1)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ORDER_OUT_OF_RANGE_ERROR_CODE);
    }

    @Test
    void should_refuse_order_change_when_task_board_is_closed() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-order?newOrder={newOrder}", CLOSED_BOARD_ENTRY_ID, 0)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(BOARD_CLOSED_ERROR_CODE);
    }

    @Test
    void should_move_entry_below_entry_given_as_before_in_filtered_order() {
        List<String> expectedTaskIds = List.of(API_TASK_ID, RELEASE_TASK_ID, DOCS_TASK_ID);
        List<Integer> expectedOrders = List.of(0, 1, 2);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-filtered-order?taskBoardEntryIdBefore={before}&taskBoardEntryIdAfter=", DOCS_ENTRY_ID, RELEASE_ENTRY_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        List<Integer> orders = boardJson.read("$.data.content[*].order");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
        assertThat(orders).isEqualTo(expectedOrders);
    }

    @Test
    void should_move_entry_above_entry_given_as_after_in_filtered_order() {
        List<String> expectedTaskIds = List.of(RELEASE_TASK_ID, DOCS_TASK_ID, API_TASK_ID);
        List<Integer> expectedOrders = List.of(0, 1, 2);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-filtered-order?taskBoardEntryIdBefore=&taskBoardEntryIdAfter={after}", RELEASE_ENTRY_ID, DOCS_ENTRY_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext boardJson = filterSprintBoard();
        List<String> taskIds = boardJson.read("$.data.content[*].taskId");
        List<Integer> orders = boardJson.read("$.data.content[*].order");
        assertThat(taskIds).isEqualTo(expectedTaskIds);
        assertThat(orders).isEqualTo(expectedOrders);
    }

    @Test
    void should_refuse_filtered_order_change_when_neither_neighbour_is_given() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/{taskBoardEntryId}/change-filtered-order?taskBoardEntryIdBefore=&taskBoardEntryIdAfter=", DOCS_ENTRY_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
    }

    @Test
    void should_filter_task_board_entries_by_workflow_status() {
        TaskBoardEntryFilterRequest request = new TaskBoardEntryFilterRequest();
        List<String> workflowStatusIds = List.of(STARTED_STATUS_ID);
        request.setWorkflowStatusIdList(workflowStatusIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/from-task-board/{taskBoardId}/filter?page=0", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> taskIds = responseJson.read("$.data.content[*].taskId");
        List<String> taskBoardEntryIds = responseJson.read("$.data.content[*].taskBoardEntryId");
        String firstTaskTitle = responseJson.read("$.data.content[0].task.title");
        Integer totalElements = responseJson.read("$.data.totalElements");
        assertThat(taskIds).containsExactly(API_TASK_ID);
        assertThat(taskBoardEntryIds).containsExactly(API_ENTRY_ID);
        assertThat(firstTaskTitle).isEqualTo("Build board api");
        assertThat(totalElements).isEqualTo(1);
    }

    @Test
    void should_filter_task_board_entries_by_owner() {
        TaskBoardEntryFilterRequest request = new TaskBoardEntryFilterRequest();
        List<String> ownerIds = List.of(OWNER_ACCOUNT_ID);
        request.setOwnerIds(ownerIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/from-task-board/{taskBoardId}/filter?page=0", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> taskIds = responseJson.read("$.data.content[*].taskId");
        assertThat(taskIds).containsExactly(DOCS_TASK_ID, RELEASE_TASK_ID);
    }

    @Test
    void should_refuse_task_board_entry_filter_when_account_is_not_project_member() {
        TaskBoardEntryFilterRequest request = new TaskBoardEntryFilterRequest();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/from-task-board/{taskBoardId}/filter?page=0", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private DocumentContext filterSprintBoard() {
        TaskBoardEntryFilterRequest request = new TaskBoardEntryFilterRequest();
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_BOARD_ENTRY_BASE_URL + "/from-task-board/{taskBoardId}/filter?page=0", SPRINT_BOARD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return readResponseJson(result);
    }

    private DocumentContext readResponseJson(EntityExchangeResult<BaseResponse> result) {
        byte[] responseBodyContent = result.getResponseBodyContent();
        String responseBody = new String(responseBodyContent, StandardCharsets.UTF_8);
        return JsonPath.parse(responseBody);
    }
}

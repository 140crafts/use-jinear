package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskFeedItemListDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskFeedItemResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskFeedItemControllerIT extends BaseIT {

    private static final String TASK_FEED_ITEM_URL = "/v1/task/feed-item/from-task/{taskId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Test
    void should_count_all_feed_items_of_task_and_list_none_from_feeds_the_account_is_not_a_member_of() {
        EntityExchangeResult<TaskFeedItemResponse> result = restTestClient.get()
                .uri(TASK_FEED_ITEM_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskFeedItemResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskFeedItemListDto taskFeedItemListDto = result.getResponseBody().getTaskFeedItemListDto();
        assertThat(taskFeedItemListDto.getTotalItemCount()).isEqualTo(1L);
        assertThat(taskFeedItemListDto.getFeedContentItemList()).isEmpty();
    }

    @Test
    void should_retrieve_no_feed_items_when_task_has_none() {
        EntityExchangeResult<TaskFeedItemResponse> result = restTestClient.get()
                .uri(TASK_FEED_ITEM_URL, "it-task-second")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskFeedItemResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskFeedItemListDto taskFeedItemListDto = result.getResponseBody().getTaskFeedItemListDto();
        assertThat(taskFeedItemListDto.getTotalItemCount()).isZero();
        assertThat(taskFeedItemListDto.getFeedContentItemList()).isEmpty();
    }

    @Test
    void should_refuse_feed_item_retrieval_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_FEED_ITEM_URL, "it-task-hidden-child")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_feed_item_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_FEED_ITEM_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_task_of_feed_items_is_deleted() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_FEED_ITEM_URL, "it-task-deleted")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_feed_item_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_FEED_ITEM_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}

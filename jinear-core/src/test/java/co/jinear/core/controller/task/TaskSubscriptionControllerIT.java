package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskSubscriptionDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskSubscribersListingResponse;
import co.jinear.core.model.response.task.TaskSubscriptionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskSubscriptionControllerIT extends BaseIT {

    private static final String TASK_SUBSCRIPTION_URL = "/v1/task/{taskId}/subscription";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String SECOND_TASK_ID = "it-task-second";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String MEMBER_SUBSCRIPTION_OF_FIRST_TASK_ID = "it-task-subscription-first-member";
    private static final String OWNER_SUBSCRIPTION_OF_FIRST_TASK_ID = "it-task-subscription-first-owner";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_task_subscription_of_account() {
        EntityExchangeResult<TaskSubscriptionResponse> result = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskSubscriptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskSubscriptionDto taskSubscriptionDto = result.getResponseBody().getTaskSubscriptionDto();
        assertThat(taskSubscriptionDto.getTaskSubscriptionId()).isEqualTo(MEMBER_SUBSCRIPTION_OF_FIRST_TASK_ID);
        assertThat(taskSubscriptionDto.getTaskId()).isEqualTo(FIRST_TASK_ID);
        assertThat(taskSubscriptionDto.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_retrieve_empty_task_subscription_when_account_is_not_subscribed() {
        EntityExchangeResult<TaskSubscriptionResponse> result = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL, SECOND_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskSubscriptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskSubscriptionDto()).isNull();
    }

    @Test
    void should_refuse_task_subscription_retrieval_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL, HIDDEN_CHILD_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_task_subscription_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_task_subscription_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_all_subscribers_with_their_profiles() {
        EntityExchangeResult<TaskSubscribersListingResponse> result = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL + "/list", FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskSubscribersListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskSubscriptionDto> subscribers = result.getResponseBody().getTaskSubscriptionDtoList();
        assertThat(subscribers)
                .extracting(TaskSubscriptionDto::getAccountId)
                .containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(subscribers)
                .extracting(subscriber -> subscriber.getPlainAccountProfileDto().getUsername())
                .containsExactlyInAnyOrder("owner", "member");
    }

    @Test
    void should_initialize_task_subscription() {
        EntityExchangeResult<TaskSubscriptionResponse> result = restTestClient.post()
                .uri(TASK_SUBSCRIPTION_URL, SECOND_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskSubscriptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskSubscriptionDto taskSubscriptionDto = result.getResponseBody().getTaskSubscriptionDto();
        assertThat(taskSubscriptionDto.getTaskSubscriptionId()).isNotBlank();
        assertThat(taskSubscriptionDto.getTaskId()).isEqualTo(SECOND_TASK_ID);
        assertThat(taskSubscriptionDto.getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(retrieveActiveSubscriptionIds(SECOND_TASK_ID, OWNER_ACCOUNT_ID)).containsExactly(taskSubscriptionDto.getTaskSubscriptionId());
    }

    @Test
    void should_return_existing_task_subscription_when_account_is_already_subscribed() {
        EntityExchangeResult<TaskSubscriptionResponse> result = restTestClient.post()
                .uri(TASK_SUBSCRIPTION_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskSubscriptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getTaskSubscriptionDto().getTaskSubscriptionId()).isEqualTo(OWNER_SUBSCRIPTION_OF_FIRST_TASK_ID);
        assertThat(retrieveActiveSubscriptionIds(FIRST_TASK_ID, OWNER_ACCOUNT_ID)).containsExactly(OWNER_SUBSCRIPTION_OF_FIRST_TASK_ID);
    }

    @Test
    void should_refuse_task_subscription_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_SUBSCRIPTION_URL, HIDDEN_CHILD_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveActiveSubscriptionIds(HIDDEN_CHILD_TASK_ID, MEMBER_ACCOUNT_ID)).isEmpty();
    }

    @Test
    void should_remove_task_subscription() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_SUBSCRIPTION_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<TaskSubscriptionResponse> retrieveResult = restTestClient.get()
                .uri(TASK_SUBSCRIPTION_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskSubscriptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getTaskSubscriptionDto()).isNull();
        String passiveId = jdbcTemplate.queryForObject("select passive_id from task_subscription where task_subscription_id = ?", String.class, MEMBER_SUBSCRIPTION_OF_FIRST_TASK_ID);
        assertThat(passiveId).isNotBlank();
        assertThat(retrieveActiveSubscriptionIds(FIRST_TASK_ID, OWNER_ACCOUNT_ID)).containsExactly(OWNER_SUBSCRIPTION_OF_FIRST_TASK_ID);
    }

    @Test
    void should_return_not_found_when_removed_subscription_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_SUBSCRIPTION_URL, SECOND_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    private List<String> retrieveActiveSubscriptionIds(String taskId, String accountId) {
        return jdbcTemplate.queryForList("select task_subscription_id from task_subscription where task_id = ? and account_id = ? and passive_id is null", String.class, taskId, accountId);
    }
}

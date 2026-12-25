package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskListingControllerIT extends BaseIT {

    private static final String TASK_FILTER_URL = "/v1/task/list/filter";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String PRIVATE_PROJECT_ID = "it-task-project-private";
    private static final String ARCHIVED_PROJECT_ID = "it-task-project-archived";
    private static final String TOPIC_ID = "it-task-topic";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String TASK_BOARD_ORDER_SINGLE_BOARD_ERROR_CODE = "18301";

    @Test
    void should_list_tasks_of_all_projects_of_member_without_tasks_hidden_from_member() {
        TaskFilterRequest request = buildRequest();

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskPage taskPage = result.getResponseBody().getTaskPage();
        assertThat(taskPage.getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-hidden-parent", "it-task-completed", "it-task-subtask", "it-task-second", "it-task-first");
        assertThat(taskPage.getTotalElements()).isEqualTo(5L);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_listing_archived_project_add.sql")
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    void should_list_tasks_of_all_projects_of_member_without_tasks_of_archived_projects_when_no_project_is_requested() {
        TaskFilterRequest request = buildRequest();

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-hidden-parent", "it-task-completed", "it-task-subtask", "it-task-second", "it-task-first");
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_listing_archived_project_add.sql")
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    void should_list_tasks_of_archived_project_when_archived_project_is_requested() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(ARCHIVED_PROJECT_ID));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-archived");
    }

    @Test
    void should_list_all_tasks_of_workspace_projects_for_project_admin() {
        TaskFilterRequest request = buildRequest();

        EntityExchangeResult<TaskPageResponse> result = filter(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-private", "it-task-hidden-child", "it-task-hidden-parent", "it-task-completed", "it-task-subtask", "it-task-second", "it-task-first");
    }

    @Test
    void should_mask_related_task_hidden_from_member_in_listed_task() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of("it-task-project-hidden"));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .singleElement()
                .satisfies(taskDto -> {
                    assertThat(taskDto.getTaskId()).isEqualTo("it-task-hidden-parent");
                    assertThat(taskDto.getRelatedIn())
                            .singleElement()
                            .satisfies(relation -> {
                                assertThat(relation.getTaskRelationId()).isEqualTo("it-task-relation-hidden");
                                assertThat(relation.getTask()).isNull();
                                assertThat(relation.getTaskId()).isNull();
                            });
                });
    }

    @Test
    void should_filter_tasks_by_project_and_workflow_state_group() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID));
        request.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.BACKLOG));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-subtask", "it-task-first");
    }

    @Test
    void should_filter_tasks_by_workflow_status_id() {
        TaskFilterRequest request = buildRequest();
        request.setWorkflowStatusIdList(List.of("it-status-started"));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-second");
    }

    @Test
    void should_filter_tasks_by_assignee() {
        TaskFilterRequest request = buildRequest();
        request.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-first");
    }

    @Test
    void should_filter_tasks_by_owner() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID));
        request.setOwnerIds(List.of(MEMBER_ACCOUNT_ID));

        EntityExchangeResult<TaskPageResponse> result = filter(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-second");
    }

    @Test
    void should_filter_tasks_by_topic() {
        TaskFilterRequest request = buildRequest();
        request.setTopicIds(List.of(TOPIC_ID));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-first");
    }

    @Test
    void should_filter_tasks_by_task_tag() {
        TaskFilterRequest request = buildRequest();
        request.setTaskTags(List.of("JIT-2", "prv-1"));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-second");
    }

    @Test
    void should_filter_tasks_with_dates_in_timespan() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID));
        request.setTimespanStart(ZonedDateTime.now().minusDays(3));
        request.setTimespanEnd(ZonedDateTime.now().plusDays(3));

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTaskPage().getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-completed", "it-task-second", "it-task-first");
    }

    @Test
    void should_list_requested_page_of_tasks_oldest_first() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID));
        request.setSort(FilterSort.IDATE_ASC);
        request.setPage(1);
        request.setSize(2);

        EntityExchangeResult<TaskPageResponse> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskPage taskPage = result.getResponseBody().getTaskPage();
        assertThat(taskPage.getContent())
                .extracting(TaskDto::getTaskId)
                .containsExactly("it-task-subtask", "it-task-completed");
        assertThat(taskPage.getNumber()).isEqualTo(1);
        assertThat(taskPage.getSize()).isEqualTo(2);
        assertThat(taskPage.getTotalElements()).isEqualTo(4L);
        assertThat(taskPage.getTotalPages()).isEqualTo(2);
    }

    @Test
    void should_refuse_task_listing_when_account_is_not_in_requested_project() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID, PRIVATE_PROJECT_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_task_listing_when_account_is_not_in_workspace() {
        TaskFilterRequest request = buildRequest();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_task_listing_sorted_by_board_order_without_a_single_board() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TASK_BOARD_ORDER_SINGLE_BOARD_ERROR_CODE);
    }

    @Test
    void should_refuse_task_listing_when_page_size_is_above_limit() {
        TaskFilterRequest request = buildRequest();
        request.setSize(251);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_task_listing_without_session() {
        TaskFilterRequest request = buildRequest();

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TASK_FILTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private TaskFilterRequest buildRequest() {
        TaskFilterRequest request = new TaskFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        return request;
    }

    private EntityExchangeResult<TaskPageResponse> filter(String accountId, TaskFilterRequest request) {
        return restTestClient.post()
                .uri(TASK_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(TaskPageResponse.class)
                .returnResult();
    }

    @Getter
    @Setter
    private static class TaskPageResponse extends BaseResponse {

        @JsonProperty("data")
        private TaskPage taskPage;
    }

    @Getter
    @Setter
    private static class TaskPage {

        private List<TaskDto> content;
        private int number;
        private int size;
        private int totalPages;
        private long totalElements;
    }
}

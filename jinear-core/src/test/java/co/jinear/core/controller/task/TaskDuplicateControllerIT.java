package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.awaitility.Awaitility.await;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql", "classpath:sql/task_duplicate_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_duplicate_revert.sql", "classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskDuplicateControllerIT extends BaseIT {

    private static final String DUPLICATE_URL = "/v1/task/{taskId}/duplicate";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String SOURCE_TASK_ID = "it-task-subtask";
    private static final String PARENT_TASK_ID = "it-task-first";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_copy_content_of_task_into_a_new_backlog_task_owned_by_caller() {
        TaskDto source = retrieveSourceTask();

        EntityExchangeResult<TaskResponse> result = duplicate(SOURCE_TASK_ID, MEMBER_ACCOUNT_ID, TaskResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskDto duplicated = result.getResponseBody().getTaskDto();
        assertThat(duplicated.getTaskId()).isNotBlank().isNotEqualTo(SOURCE_TASK_ID);
        assertThat(duplicated.getProjectTagNo()).isEqualTo(6);
        assertThat(duplicated.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(duplicated.getWorkflowStatusId()).isEqualTo("it-status-backlog");
        assertThat(duplicated.getTitle()).isEqualTo("Draft changelog");
        assertThat(duplicated.getDescription().getValue()).isEqualTo("<p>List every change</p>");
        assertThat(duplicated.getDescription().getRichTextId()).isNotEqualTo("it-duplicate-description");
        assertThat(duplicated.getTopicId()).isEqualTo("it-task-topic");
        assertThat(duplicated.getAssignedTo()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(duplicated.getAssignedDate().toInstant()).isEqualTo(source.getAssignedDate().toInstant());
        assertThat(duplicated.getDueDate().toInstant()).isEqualTo(source.getDueDate().toInstant());
        assertThat(duplicated.getHasPreciseAssignedDate()).isTrue();
        assertThat(duplicated.getHasPreciseDueDate()).isFalse();
        assertThat(duplicated.getDuplicatedFromTask().getTaskId()).isEqualTo(SOURCE_TASK_ID);
        assertThat(duplicated.getDuplicatedFromTask().getProjectTagNo()).isEqualTo(3);
        assertThat(duplicated.getRelations()).extracting(TaskRelationDto::getRelatedTaskId).containsExactly(PARENT_TASK_ID);
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            List<String> activityTypes = jdbcTemplate.queryForList("select activity_type from workspace_activity where task_id = ?", String.class, duplicated.getTaskId());
            assertThat(activityTypes).containsExactlyInAnyOrder("TASK_INITIALIZED", "RELATION_INITIALIZED");
        });
    }

    @Test
    void should_copy_checklists_in_order_with_every_item_unchecked_and_leave_source_unchanged() {
        TaskDto duplicated = duplicate(SOURCE_TASK_ID, OWNER_ACCOUNT_ID, TaskResponse.class).getResponseBody().getTaskDto();

        assertThat(duplicated.getChecklists()).extracting(ChecklistDto::getTitle).containsExactlyInAnyOrder("Before release", "After release");
        List<String> titlesInCreationOrder = jdbcTemplate.queryForList("select title from checklist where task_id = ? order by idate", String.class, duplicated.getTaskId());
        assertThat(titlesInCreationOrder).containsExactly("Before release", "After release");
        List<String> itemsInCreationOrder = jdbcTemplate.queryForList("select item.label from checklist_item item join checklist on checklist.checklist_id = item.checklist_id where checklist.task_id = ? order by item.idate", String.class, duplicated.getTaskId());
        assertThat(itemsInCreationOrder).containsExactly("Write docs", "Run tests", "Ask for review");
        assertThat(duplicated.getChecklists())
                .flatExtracting(ChecklistDto::getChecklistItems)
                .extracting(ChecklistItemDto::getIsChecked)
                .containsOnly(false);
        Boolean sourceItemChecked = jdbcTemplate.queryForObject("select is_checked from checklist_item where checklist_item_id = 'it-duplicate-item-1'", Boolean.class);
        assertThat(sourceItemChecked).isTrue();
    }

    @Test
    void should_leave_out_people_without_project_access_and_deleted_options_and_allow_missing_required_field() {
        TaskDto duplicated = duplicate(SOURCE_TASK_ID, OWNER_ACCOUNT_ID, TaskResponse.class).getResponseBody().getTaskDto();

        assertThat(duplicated.getTaskCollaborators()).extracting(TaskCollaboratorDto::getAccountId).containsExactly(OWNER_ACCOUNT_ID);
        assertThat(duplicated.getCustomFieldsWithValues())
                .flatExtracting(field -> field.getValues())
                .extracting(TaskCustomFieldValueDto::getTextValue, TaskCustomFieldValueDto::getOptionId)
                .containsExactlyInAnyOrder(tuple("Acme", null), tuple(null, "it-duplicate-option-api"));
    }

    @Test
    void should_refuse_duplication_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = duplicate(HIDDEN_CHILD_TASK_ID, MEMBER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_duplication_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = duplicate(SOURCE_TASK_ID, OUTSIDER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_task_is_deleted() {
        EntityExchangeResult<BaseResponse> result = duplicate("it-task-deleted", OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_duplication_without_session() {
        EntityExchangeResult<BaseResponse> result = exchangeDuplicate(SOURCE_TASK_ID, buildGuestHeaders(), BaseResponse.class);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_show_source_on_the_copy_until_the_source_is_deleted() {
        duplicate(SOURCE_TASK_ID, OWNER_ACCOUNT_ID, TaskResponse.class);

        TaskDto duplicated = retrieveTask("jit-6", MEMBER_ACCOUNT_ID);
        jdbcTemplate.update("update task set passive_id = 'it-duplicate-passive' where task_id = ?", SOURCE_TASK_ID);
        TaskDto duplicatedAfterSourceIsDeleted = retrieveTask("jit-6", MEMBER_ACCOUNT_ID);

        assertThat(duplicated.getDuplicatedFromTask().getTaskId()).isEqualTo(SOURCE_TASK_ID);
        assertThat(duplicated.getDuplicatedFromTask().getUrl()).endsWith("jit-3");
        assertThat(duplicatedAfterSourceIsDeleted.getDuplicatedFromTask()).isNull();
    }

    @Test
    void should_hide_source_from_member_that_sees_only_the_copy() {
        String duplicatedTaskId = duplicate(HIDDEN_CHILD_TASK_ID, OWNER_ACCOUNT_ID, TaskResponse.class).getResponseBody().getTaskDto().getTaskId();
        jdbcTemplate.update("update task set assigned_to = ? where task_id = ?", MEMBER_ACCOUNT_ID, duplicatedTaskId);

        TaskDto seenByMember = retrieveTask("hid-3", MEMBER_ACCOUNT_ID);
        TaskDto seenByAdmin = retrieveTask("hid-3", OWNER_ACCOUNT_ID);

        assertThat(seenByMember.getTaskId()).isEqualTo(duplicatedTaskId);
        assertThat(seenByMember.getDuplicatedFromTask()).isNull();
        assertThat(seenByAdmin.getDuplicatedFromTask().getTaskId()).isEqualTo(HIDDEN_CHILD_TASK_ID);
    }

    private TaskDto retrieveSourceTask() {
        return retrieveTask("jit-3", OWNER_ACCOUNT_ID);
    }

    private TaskDto retrieveTask(String taskTag, String accountId) {
        return restTestClient.get()
                .uri("/v1/task/from-workspace/jinear-it/{taskTag}", taskTag)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult()
                .getResponseBody()
                .getTaskDto();
    }

    private <T> EntityExchangeResult<T> duplicate(String taskId, String accountId, Class<T> responseType) {
        return exchangeDuplicate(taskId, buildMemberHeaders(accountId), responseType);
    }

    private <T> EntityExchangeResult<T> exchangeDuplicate(String taskId, HttpHeaders requestHeaders, Class<T> responseType) {
        return restTestClient.post()
                .uri(DUPLICATE_URL, taskId)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }
}

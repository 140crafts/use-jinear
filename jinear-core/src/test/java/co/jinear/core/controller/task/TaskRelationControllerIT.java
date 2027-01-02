package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.request.task.TaskRelationInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskRelationResponse;
import co.jinear.core.model.response.task.TaskResponse;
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
class TaskRelationControllerIT extends BaseIT {

    private static final String TASK_RELATION_URL = "/v1/task/relation";
    private static final String TASK_BY_TAG_URL = "/v1/task/from-workspace/{workspaceName}/{taskTag}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String SECOND_TASK_ID = "it-task-second";
    private static final String SUBTASK_TASK_ID = "it-task-subtask";
    private static final String PRIVATE_TASK_ID = "it-task-private";
    private static final String HIDDEN_PARENT_TASK_ID = "it-task-hidden-parent";
    private static final String HIDDEN_CHILD_TASK_ID = "it-task-hidden-child";
    private static final String SUBTASK_RELATION_ID = "it-task-relation-subtask";
    private static final String HIDDEN_RELATION_ID = "it-task-relation-hidden";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String UNKNOWN_ERROR_CODE = "99999";
    private static final String CANNOT_RELATE_SELF_ERROR_CODE = "18101";
    private static final String RELATION_ALREADY_EXISTS_ERROR_CODE = "18102";
    private static final String RELATION_CREATES_CIRCLE_ERROR_CODE = "18103";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_task_relation() {
        TaskRelationInitializeRequest request = buildRequest(SECOND_TASK_ID, FIRST_TASK_ID);

        EntityExchangeResult<TaskRelationResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskRelationResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(MEMBER_ACCOUNT_ID, "jit-2");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskRelationDto taskRelationDto = result.getResponseBody().getTaskRelationDto();
        assertThat(taskRelationDto.getTaskRelationId()).isNotBlank();
        assertThat(taskRelationDto.getTaskId()).isEqualTo(SECOND_TASK_ID);
        assertThat(taskRelationDto.getRelatedTaskId()).isEqualTo(FIRST_TASK_ID);
        assertThat(taskRelationDto.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
        assertThat(storedTaskDto.getRelations())
                .singleElement()
                .satisfies(relation -> {
                    assertThat(relation.getTaskRelationId()).isEqualTo(taskRelationDto.getTaskRelationId());
                    assertThat(relation.getRelatedTask().getTitle()).isEqualTo("Write release notes");
                });
        List<String> activityTaskIds = jdbcTemplate.queryForList("select task_id from workspace_activity where related_object_id = ? and activity_type = 'RELATION_INITIALIZED'", String.class, taskRelationDto.getTaskRelationId());
        assertThat(activityTaskIds).containsExactlyInAnyOrder(SECOND_TASK_ID, FIRST_TASK_ID);
    }

    @Test
    void should_refuse_task_relation_when_it_already_exists() {
        TaskRelationInitializeRequest request = buildRequest(SUBTASK_TASK_ID, FIRST_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(RELATION_ALREADY_EXISTS_ERROR_CODE);
        assertThat(countActiveRelationsOf(SUBTASK_TASK_ID)).isEqualTo(1);
    }

    @Test
    void should_refuse_task_relation_to_itself() {
        TaskRelationInitializeRequest request = buildRequest(FIRST_TASK_ID, FIRST_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CANNOT_RELATE_SELF_ERROR_CODE);
        assertThat(countActiveRelationsOf(FIRST_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_task_relation_when_task_is_parent_of_related_task() {
        EntityExchangeResult<BaseResponse> result = initializeRelation(FIRST_TASK_ID, SUBTASK_TASK_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(RELATION_CREATES_CIRCLE_ERROR_CODE);
        assertThat(countActiveRelationsOf(FIRST_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_task_relation_when_task_is_parent_of_parent_of_related_task() {
        insertSubtaskRelation("it-task-relation-second", SECOND_TASK_ID, SUBTASK_TASK_ID);

        EntityExchangeResult<BaseResponse> result = initializeRelation(FIRST_TASK_ID, SECOND_TASK_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(RELATION_CREATES_CIRCLE_ERROR_CODE);
        assertThat(countActiveRelationsOf(FIRST_TASK_ID)).isZero();
    }

    @Test
    void should_initialize_reversed_task_relation_after_first_relation_is_removed() {
        jdbcTemplate.update("update task_relation set passive_id = 'it-relation-passive' where task_relation_id = ?", SUBTASK_RELATION_ID);

        EntityExchangeResult<BaseResponse> result = initializeRelation(FIRST_TASK_ID, SUBTASK_TASK_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(countActiveRelationsOf(FIRST_TASK_ID)).isEqualTo(1);
    }

    @Test
    void should_initialize_task_relation_under_tasks_that_are_already_in_a_circle() {
        insertSubtaskRelation("it-task-relation-circle", FIRST_TASK_ID, SUBTASK_TASK_ID);

        EntityExchangeResult<BaseResponse> result = initializeRelation(SECOND_TASK_ID, FIRST_TASK_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(countActiveRelationsOf(SECOND_TASK_ID)).isEqualTo(1);
    }

    @Test
    void should_refuse_task_relation_between_tasks_of_different_projects() {
        TaskRelationInitializeRequest request = buildRequest(FIRST_TASK_ID, PRIVATE_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countActiveRelationsOf(FIRST_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_task_relation_when_related_task_is_hidden_from_project_member() {
        TaskRelationInitializeRequest request = buildRequest(HIDDEN_PARENT_TASK_ID, HIDDEN_CHILD_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(countActiveRelationsOf(HIDDEN_PARENT_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_task_relation_when_account_is_not_in_workspace() {
        TaskRelationInitializeRequest request = buildRequest(SECOND_TASK_ID, FIRST_TASK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countActiveRelationsOf(SECOND_TASK_ID)).isZero();
    }

    @Test
    void should_refuse_task_relation_when_relation_type_is_missing() {
        TaskRelationInitializeRequest request = buildRequest(SECOND_TASK_ID, FIRST_TASK_ID);
        request.setRelation(null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_task_relation_without_session() {
        TaskRelationInitializeRequest request = buildRequest(SECOND_TASK_ID, FIRST_TASK_ID);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_delete_task_relation() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_RELATION_URL + "/{relationId}", SUBTASK_RELATION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        TaskDto storedTaskDto = retrieveTaskByTag(MEMBER_ACCOUNT_ID, "jit-1");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(storedTaskDto.getRelatedIn()).isEmpty();
        String passiveId = jdbcTemplate.queryForObject("select passive_id from task_relation where task_relation_id = ?", String.class, SUBTASK_RELATION_ID);
        assertThat(passiveId).isNotBlank();
        List<String> activityTaskIds = jdbcTemplate.queryForList("select task_id from workspace_activity where related_object_id = ? and activity_type = 'RELATION_REMOVED'", String.class, SUBTASK_RELATION_ID);
        assertThat(activityTaskIds).containsExactlyInAnyOrder(SUBTASK_TASK_ID, FIRST_TASK_ID);
    }

    @Test
    void should_refuse_task_relation_deletion_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_RELATION_URL + "/{relationId}", HIDDEN_RELATION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(countActiveRelationsOf(HIDDEN_CHILD_TASK_ID)).isEqualTo(1);
    }

    @Test
    void should_return_not_found_when_deleted_relation_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_RELATION_URL + "/{relationId}", "it-task-relation-missing")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    private EntityExchangeResult<BaseResponse> initializeRelation(String taskId, String relatedTaskId) {
        TaskRelationInitializeRequest request = buildRequest(taskId, relatedTaskId);
        return restTestClient.post()
                .uri(TASK_RELATION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private void insertSubtaskRelation(String taskRelationId, String taskId, String relatedTaskId) {
        jdbcTemplate.update("insert into task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) values (?, ?, ?, 'SUBTASK', current_timestamp)", taskRelationId, taskId, relatedTaskId);
    }

    private TaskRelationInitializeRequest buildRequest(String taskId, String relatedTaskId) {
        TaskRelationInitializeRequest request = new TaskRelationInitializeRequest();
        request.setTaskId(taskId);
        request.setRelatedTaskId(relatedTaskId);
        request.setRelation(TaskRelationType.SUBTASK);
        return request;
    }

    private TaskDto retrieveTaskByTag(String accountId, String taskTag) {
        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri(TASK_BY_TAG_URL, WORKSPACE_USERNAME, taskTag)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        return result.getResponseBody().getTaskDto();
    }

    private Integer countActiveRelationsOf(String taskId) {
        return jdbcTemplate.queryForObject("select count(*) from task_relation where task_id = ? and passive_id is null", Integer.class, taskId);
    }
}

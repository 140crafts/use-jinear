package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskTopicControllerIT extends BaseIT {

    private static final String TASK_TOPIC_URL = "/v1/task/topic/{taskId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String FIRST_TASK_ID = "it-task-first";
    private static final String SECOND_TASK_ID = "it-task-second";
    private static final String TOPIC_ID = "it-task-topic";
    private static final String TOPIC_OF_PRIVATE_PROJECT_ID = "it-task-topic-private";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_update_task_topic_with_the_next_topic_tag_number() {
        EntityExchangeResult<TaskResponse> result = restTestClient.put()
                .uri(TASK_TOPIC_URL + "/{topicId}", SECOND_TASK_ID, TOPIC_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(taskDto.getTopicTagNo()).isEqualTo(2);
        Map<String, Object> storedTask = retrieveTopicColumns(SECOND_TASK_ID);
        assertThat(storedTask).containsEntry("topic_id", TOPIC_ID);
        assertThat(storedTask).containsEntry("topic_tag_no", 2);
        Map<String, Object> activity = jdbcTemplate.queryForMap("select old_state, new_state from workspace_activity where task_id = ? and activity_type = 'TASK_UPDATE_TOPIC'", SECOND_TASK_ID);
        assertThat(activity).containsEntry("old_state", null);
        assertThat(activity).containsEntry("new_state", TOPIC_ID);
    }

    @Test
    void should_refuse_task_topic_update_when_topic_is_in_another_project() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_TOPIC_URL + "/{topicId}", SECOND_TASK_ID, TOPIC_OF_PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveTopicColumns(SECOND_TASK_ID)).containsEntry("topic_id", null);
    }

    @Test
    void should_refuse_task_topic_update_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(TASK_TOPIC_URL + "/{topicId}", SECOND_TASK_ID, TOPIC_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(retrieveTopicColumns(SECOND_TASK_ID)).containsEntry("topic_id", null);
    }

    @Test
    void should_refuse_task_topic_update_without_session() {
        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(TASK_TOPIC_URL + "/{topicId}", SECOND_TASK_ID, TOPIC_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_remove_task_topic() {
        EntityExchangeResult<TaskResponse> result = restTestClient.delete()
                .uri(TASK_TOPIC_URL, FIRST_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto taskDto = result.getResponseBody().getTaskDto();
        assertThat(taskDto.getTopicId()).isNull();
        assertThat(taskDto.getTopicTagNo()).isNull();
        Map<String, Object> storedTask = retrieveTopicColumns(FIRST_TASK_ID);
        assertThat(storedTask).containsEntry("topic_id", null);
        assertThat(storedTask).containsEntry("topic_tag_no", null);
    }

    @Test
    void should_refuse_task_topic_removal_when_task_is_hidden_from_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_TOPIC_URL, "it-task-hidden-child")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    private Map<String, Object> retrieveTopicColumns(String taskId) {
        return jdbcTemplate.queryForMap("select topic_id, topic_tag_no from task where task_id = ?", taskId);
    }
}

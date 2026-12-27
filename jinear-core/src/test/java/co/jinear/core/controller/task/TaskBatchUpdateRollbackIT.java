package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.task.TaskBatchTopicUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskBatchUpdateRollbackIT extends BaseIT {

    private static final String TOPIC_URL = "/v1/task/batch-update/topic";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TOPIC_ID = "it-task-topic";

    @MockitoSpyBean
    private WorkspaceActivityService workspaceActivityService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_save_no_task_activity_or_topic_number_when_the_batch_fails_at_a_later_task() {
        doCallRealMethod()
                .doThrow(new IllegalStateException("db is down"))
                .doCallRealMethod()
                .when(workspaceActivityService)
                .createWorkspaceActivity(any());
        TaskBatchTopicUpdateRequest request = new TaskBatchTopicUpdateRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of("it-task-second", "it-task-subtask"));
        request.setTopicId(TOPIC_ID);

        EntityExchangeResult<BaseResponse> failedResult = putTopic(request);

        assertThat(failedResult.getStatus().is5xxServerError()).isTrue();
        assertThat(countTasksWithTopic()).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from workspace_activity where workspace_id = ?", Integer.class, WORKSPACE_ID)).isZero();
        assertThat(jdbcTemplate.queryForObject("select seq from topic_seq where topic_id = ?", Integer.class, TOPIC_ID)).isEqualTo(1);

        EntityExchangeResult<BaseResponse> resultOfNextTry = putTopic(request);

        assertThat(resultOfNextTry.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(countTasksWithTopic()).isEqualTo(2);
    }

    private Integer countTasksWithTopic() {
        return jdbcTemplate.queryForObject("select count(*) from task where topic_id = ? and task_id in ('it-task-second', 'it-task-subtask')", Integer.class, TOPIC_ID);
    }

    private EntityExchangeResult<BaseResponse> putTopic(TaskBatchTopicUpdateRequest request) {
        return restTestClient.put()
                .uri(TOPIC_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}

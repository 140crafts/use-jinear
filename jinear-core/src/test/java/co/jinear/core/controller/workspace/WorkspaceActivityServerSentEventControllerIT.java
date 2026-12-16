package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class WorkspaceActivityServerSentEventControllerIT extends BaseIT {

    private static final String ACTIVITY_SSE_URL = "/v1/sse/workspace/activity/{workspaceId}";
    private static final String WORKSPACE_ID = "it-workspace";

    @Test
    void should_refuse_activity_stream_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(ACTIVITY_SSE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}

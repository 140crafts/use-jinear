package co.jinear.core.controller.project;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class ProjectQueryControllerIT extends BaseIT {

    private static final String ARCHIVED_PROJECTS_URL = "/v1/project/query/archived/{workspaceId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_list_archived_projects_for_the_workspace_owner() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(ARCHIVED_PROJECTS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode content = result.getResponseBody().path("data").path("content");
        assertThat(content.isArray()).isTrue();
        assertThat(content.size()).isZero();
    }

    @Test
    void should_refuse_archived_projects_for_member_without_admin_role() {
        EntityExchangeResult<BaseResponse> result = retrieveArchivedProjects(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_archived_projects_for_account_outside_workspace() {
        EntityExchangeResult<BaseResponse> result = retrieveArchivedProjects(OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    private EntityExchangeResult<BaseResponse> retrieveArchivedProjects(String accountId) {
        return restTestClient.get()
                .uri(ARCHIVED_PROJECTS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}

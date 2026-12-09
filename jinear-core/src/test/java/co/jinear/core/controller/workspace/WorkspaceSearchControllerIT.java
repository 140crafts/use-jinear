package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.workspace.WorkspaceSearchType;
import co.jinear.core.model.request.workspace.WorkspaceSearchRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class WorkspaceSearchControllerIT extends BaseIT {

    private static final String WORKSPACE_SEARCH_URL = "/v1/workspace/search";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_refuse_search_when_account_is_not_in_workspace() {
        WorkspaceSearchRequest request = buildSearchRequest("roadmap", List.of(WorkspaceSearchType.TASK));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_search_when_query_is_blank() {
        WorkspaceSearchRequest request = buildSearchRequest(" ", List.of(WorkspaceSearchType.TASK));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_search_when_a_type_is_null() {
        List<String> types = new ArrayList<>();
        types.add(null);
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("workspaceId", WORKSPACE_ID);
        requestBody.put("query", "roadmap");
        requestBody.put("types", types);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(requestBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_search_without_session() {
        WorkspaceSearchRequest request = buildSearchRequest("roadmap", List.of(WorkspaceSearchType.TASK));

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(WORKSPACE_SEARCH_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private WorkspaceSearchRequest buildSearchRequest(String query, List<WorkspaceSearchType> types) {
        WorkspaceSearchRequest request = new WorkspaceSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setQuery(query);
        request.setTypes(types);
        return request;
    }
}

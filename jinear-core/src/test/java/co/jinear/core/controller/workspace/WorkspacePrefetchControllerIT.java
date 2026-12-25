package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.workspace.WorkspacePrefetchRequest;
import co.jinear.core.model.request.workspace.WorkspacePrefetchTimespanRequest;
import co.jinear.core.model.response.BaseResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_prefetch_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/workspace_prefetch_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class WorkspacePrefetchControllerIT extends BaseIT {

    private static final String PREFETCH_URL = "/v1/workspace/prefetch";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String SECOND_PROJECT_ID = "it-project-prefetch-second";
    private static final String NOTEBOOK_ID = "it-notebook";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_prefetch_the_workspace_bundle_of_a_member() {
        WorkspacePrefetchRequest request = buildPrefetchRequest(null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> workspaceProjectIds = body.read("$.data.workspaceProjects.data[*].projectId");
        List<String> membershipProjectIds = body.read("$.data.projectMemberships.data[*].projectId");
        List<String> prefetchedProjectIds = body.read("$.data.projects[*].projectId");
        List<String> projectMemberAccountIds = body.read("$.data.projects[0].members.data.content[*].accountId");
        Map<String, Object> groupedWorkflowStatuses = body.read("$.data.projects[0].workflowStatuses.data.groupedProjectWorkflowStatuses");
        List<String> notebookIds = body.read("$.data.notebooks.data.content[*].notebookId");
        Integer storageLimit = body.read("$.data.workspaceMediaLimits.data.storageLimit");
        List<Object> calendarEvents = body.read("$.data.calendarEvents");
        Map<String, Object> topicsOfAccountActiveProjectsGroupedByProjectId = body.read("$.data.topicsOfAccountActiveProjectsGroupedByProjectId.data");
        assertThat(workspaceProjectIds).containsExactly(PROJECT_ID);
        assertThat(membershipProjectIds).containsExactly(PROJECT_ID);
        assertThat(prefetchedProjectIds).containsExactly(PROJECT_ID);
        assertThat(projectMemberAccountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(groupedWorkflowStatuses).containsOnlyKeys("BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED");
        assertThat(notebookIds).containsExactly(NOTEBOOK_ID);
        assertThat(storageLimit).isEqualTo(1024);
        assertThat(calendarEvents).hasSize(1);
        assertThat(topicsOfAccountActiveProjectsGroupedByProjectId).containsOnlyKeys(PROJECT_ID);
    }

    @Test
    void should_prefetch_only_as_many_projects_as_the_project_limit() {
        WorkspacePrefetchRequest request = buildPrefetchRequest(1);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> membershipProjectIds = body.read("$.data.projectMemberships.data[*].projectId");
        List<String> prefetchedProjectIds = body.read("$.data.projects[*].projectId");
        assertThat(membershipProjectIds).containsExactly(PROJECT_ID, SECOND_PROJECT_ID);
        assertThat(prefetchedProjectIds).containsExactly(PROJECT_ID);
    }

    @Test
    void should_refuse_prefetch_when_account_is_not_in_workspace() {
        WorkspacePrefetchRequest request = buildPrefetchRequest(null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_prefetch_when_project_limit_is_below_one() {
        WorkspacePrefetchRequest request = buildPrefetchRequest(0);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_prefetch_when_calendar_timespans_are_missing() {
        WorkspacePrefetchRequest request = buildPrefetchRequest(null);
        request.setCalendarTimespans(null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_prefetch_without_session() {
        WorkspacePrefetchRequest request = buildPrefetchRequest(null);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private WorkspacePrefetchRequest buildPrefetchRequest(Integer projectLimit) {
        WorkspacePrefetchTimespanRequest timespan = new WorkspacePrefetchTimespanRequest();
        ZonedDateTime timespanStart = ZonedDateTime.parse("2026-12-01T00:00:00Z");
        ZonedDateTime timespanEnd = ZonedDateTime.parse("2026-12-31T23:59:59Z");
        timespan.setTimespanStart(timespanStart);
        timespan.setTimespanEnd(timespanEnd);
        WorkspacePrefetchRequest request = new WorkspacePrefetchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setCalendarTimespans(List.of(timespan));
        request.setMaterialFilters(List.of());
        request.setProjectLimit(projectLimit);
        return request;
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_activity_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/workspace_activity_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class WorkspaceActivityControllerIT extends BaseIT {

    private static final String ACTIVITY_FILTER_URL = "/v1/workspace/activity/filter";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PRIVATE_TEAM_ID = "it-team-activity-private";
    private static final String TASK_ID = "it-activity-task";
    private static final String MEMBER_JOIN_ACTIVITY_ID = "it-activity-member-join";
    private static final String TASK_TITLE_ACTIVITY_ID = "it-activity-task-title";
    private static final String PRIVATE_TEAM_ACTIVITY_ID = "it-activity-private-team";
    private static final String NOTE_TITLE_ACTIVITY_ID = "it-activity-note-title";
    private static final String BOARD_TITLE_ACTIVITY_ID = "it-activity-board-title";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_list_workspace_activities_of_the_teams_of_the_account() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> activityIds = body.read("$.data.content[*].workspaceActivityId");
        List<String> teamNames = body.read("$.data.content[*].teamDto.name");
        Integer totalElements = body.read("$.data.totalElements");
        assertThat(activityIds).containsExactlyInAnyOrder(MEMBER_JOIN_ACTIVITY_ID, TASK_TITLE_ACTIVITY_ID);
        assertThat(teamNames).containsOnly("Jinear IT");
        assertThat(totalElements).isEqualTo(2);
    }

    @Test
    void should_list_workspace_activities_of_every_team_of_the_owner() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activityIds = readJson(result).read("$.data.content[*].workspaceActivityId");
        assertThat(activityIds).containsExactlyInAnyOrder(MEMBER_JOIN_ACTIVITY_ID, TASK_TITLE_ACTIVITY_ID, PRIVATE_TEAM_ACTIVITY_ID);
    }

    @Test
    void should_not_list_activity_that_has_no_team() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activityIds = readJson(result).read("$.data.content[*].workspaceActivityId");
        assertThat(activityIds).doesNotContain(NOTE_TITLE_ACTIVITY_ID);
    }

    @Test
    void should_not_list_activity_of_a_team_when_its_type_is_not_shown_in_activity_lists() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activityIds = readJson(result).read("$.data.content[*].workspaceActivityId");
        assertThat(activityIds).doesNotContain(BOARD_TITLE_ACTIVITY_ID);
    }

    @Test
    void should_list_activities_of_a_task() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, List.of(TASK_ID));

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> activityIds = body.read("$.data.content[*].workspaceActivityId");
        List<String> newStates = body.read("$.data.content[*].newState");
        assertThat(activityIds).containsExactly(TASK_TITLE_ACTIVITY_ID);
        assertThat(newStates).containsExactly("New title");
    }

    @Test
    void should_list_activities_of_the_requested_team() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(List.of(PRIVATE_TEAM_ID), null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activityIds = readJson(result).read("$.data.content[*].workspaceActivityId");
        assertThat(activityIds).containsExactly(PRIVATE_TEAM_ACTIVITY_ID);
    }

    @Test
    void should_refuse_activity_listing_of_a_team_the_account_is_not_member_of() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(List.of(PRIVATE_TEAM_ID), null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_activity_listing_when_team_id_list_has_a_blank_element() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(List.of(" "), null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
    }

    @Test
    void should_refuse_activity_listing_when_account_is_not_in_workspace() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_activity_listing_when_page_size_is_above_maximum() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);
        request.setSize(26);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_activity_listing_without_session() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private WorkspaceActivityFilterRequest buildFilterRequest(List<String> teamIdList, List<String> taskIds) {
        WorkspaceActivityFilterRequest request = new WorkspaceActivityFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTeamIdList(teamIdList);
        request.setTaskIds(taskIds);
        return request;
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

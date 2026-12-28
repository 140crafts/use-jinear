package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.topic.TopicInitializeRequest;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_activity_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/workspace_activity_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class WorkspaceActivityControllerIT extends BaseIT {

    private static final String ACTIVITY_FILTER_URL = "/v1/workspace/activity/filter";
    private static final String CHANGED_DOMAINS_URL = "/v1/workspace/activity/changed-domains/{workspaceId}";
    private static final String CHANGED_DOMAINS_WITH_CURSOR_URL = "/v1/workspace/activity/changed-domains/{workspaceId}?cursor={cursor}";
    private static final String CURSOR_BEFORE_EVERY_ACTIVITY = "0";
    private static final String TOPIC_URL = "/v1/topic";
    private static final String PROJECT_ID = "it-project";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PRIVATE_PROJECT_ID = "it-project-activity-private";
    private static final String TASK_ID = "it-activity-task";
    private static final String MEMBER_JOIN_ACTIVITY_ID = "it-activity-member-join";
    private static final String TASK_TITLE_ACTIVITY_ID = "it-activity-task-title";
    private static final String PRIVATE_PROJECT_ACTIVITY_ID = "it-activity-private-project";
    private static final String NOTE_TITLE_ACTIVITY_ID = "it-activity-note-title";
    private static final String BOARD_TITLE_ACTIVITY_ID = "it-activity-board-title";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_workspace_activities_of_the_projects_of_the_account() {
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
        List<String> projectNames = body.read("$.data.content[*].projectDto.name");
        Integer totalElements = body.read("$.data.totalElements");
        assertThat(activityIds).containsExactlyInAnyOrder(MEMBER_JOIN_ACTIVITY_ID, TASK_TITLE_ACTIVITY_ID);
        assertThat(projectNames).containsOnly("Jinear IT");
        assertThat(totalElements).isEqualTo(2);
    }

    @Test
    void should_show_the_client_name_only_on_an_activity_performed_by_a_connected_client() {
        jdbcTemplate.update("INSERT INTO session_info (session_info_id, account_id, provider, client_name, idate) VALUES ('it-activity-session', ?, 'OAUTH_CONNECTION', 'Claude', CURRENT_TIMESTAMP)", MEMBER_ACCOUNT_ID);
        jdbcTemplate.update("UPDATE workspace_activity SET performed_by_session_id = 'it-activity-session' WHERE workspace_activity_id = ?", TASK_TITLE_ACTIVITY_ID);
        WorkspaceActivityFilterRequest request = buildFilterRequest(null, null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        DocumentContext body = readJson(result);
        List<String> clientNames = body.read("$.data.content[*].viaClientName");
        List<String> activityIdsWithClientName = body.read("$.data.content[?(@.viaClientName)].workspaceActivityId");
        assertThat(clientNames).containsExactly("Claude");
        assertThat(activityIdsWithClientName).containsExactly(TASK_TITLE_ACTIVITY_ID);
    }

    @Test
    void should_list_workspace_activities_of_every_project_of_the_owner() {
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
        assertThat(activityIds).containsExactlyInAnyOrder(MEMBER_JOIN_ACTIVITY_ID, TASK_TITLE_ACTIVITY_ID, PRIVATE_PROJECT_ACTIVITY_ID);
    }

    @Test
    void should_not_list_activity_that_has_no_project() {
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
    void should_not_list_activity_of_a_project_when_its_type_is_not_shown_in_activity_lists() {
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
    void should_list_activities_of_the_requested_project() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(List.of(PRIVATE_PROJECT_ID), null);

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(ACTIVITY_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activityIds = readJson(result).read("$.data.content[*].workspaceActivityId");
        assertThat(activityIds).containsExactly(PRIVATE_PROJECT_ACTIVITY_ID);
    }

    @Test
    void should_refuse_activity_listing_of_a_project_the_account_is_not_member_of() {
        WorkspaceActivityFilterRequest request = buildFilterRequest(List.of(PRIVATE_PROJECT_ID), null);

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
    void should_refuse_activity_listing_when_project_id_list_has_a_blank_element() {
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

    @Test
    void should_return_cursor_and_no_changed_domain_when_cursor_is_not_given() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(CHANGED_DOMAINS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        String cursor = body.read("$.data.cursor");
        List<String> changedDomains = body.read("$.data.changedDomains");
        assertThat(cursor).containsOnlyDigits();
        assertThat(changedDomains).isEmpty();
    }

    @Test
    void should_return_domains_of_activities_the_member_can_see_after_cursor() {
        List<String> changedDomains = retrieveChangedDomains(MEMBER_ACCOUNT_ID, CURSOR_BEFORE_EVERY_ACTIVITY);

        assertThat(changedDomains).containsExactly("MEMBER", "TASK", "TASK_BOARD");
    }

    @Test
    void should_return_domains_of_projects_without_membership_and_of_every_notebook_to_workspace_owner() {
        List<String> changedDomains = retrieveChangedDomains(OWNER_ACCOUNT_ID, CURSOR_BEFORE_EVERY_ACTIVITY);

        assertThat(changedDomains).containsExactly("MEMBER", "TASK", "TASK_BOARD", "NOTE");
    }

    @Test
    void should_return_no_changed_domain_when_cursor_of_an_earlier_response_is_after_every_activity() {
        EntityExchangeResult<JsonNode> firstResult = restTestClient.get()
                .uri(CHANGED_DOMAINS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
        String cursorOfFirstResponse = readJson(firstResult).read("$.data.cursor");

        List<String> changedDomains = retrieveChangedDomains(MEMBER_ACCOUNT_ID, cursorOfFirstResponse);

        assertThat(changedDomains).isEmpty();
    }

    @Test
    void should_return_domain_of_a_change_to_other_accounts_and_leave_it_out_for_the_session_that_made_it() {
        EntityExchangeResult<JsonNode> firstResult = restTestClient.get()
                .uri(CHANGED_DOMAINS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
        String cursorBeforeChange = readJson(firstResult).read("$.data.cursor");
        TopicInitializeRequest topicInitializeRequest = new TopicInitializeRequest();
        topicInitializeRequest.setWorkspaceId(WORKSPACE_ID);
        topicInitializeRequest.setProjectId(PROJECT_ID);
        topicInitializeRequest.setName("Frontend");
        topicInitializeRequest.setTag("FE");
        restTestClient.post()
                .uri(TOPIC_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(topicInitializeRequest)
                .exchange()
                .expectStatus()
                .isCreated();

        List<String> changedDomainsOfOwner = retrieveChangedDomains(OWNER_ACCOUNT_ID, cursorBeforeChange);
        List<String> changedDomainsOfMemberSessionThatMadeTheChange = retrieveChangedDomains(MEMBER_ACCOUNT_ID, cursorBeforeChange);

        assertThat(changedDomainsOfOwner).containsExactly("TOPIC");
        assertThat(changedDomainsOfMemberSessionThatMadeTheChange).isEmpty();
    }

    @Test
    void should_refuse_changed_domains_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(CHANGED_DOMAINS_WITH_CURSOR_URL, WORKSPACE_ID, CURSOR_BEFORE_EVERY_ACTIVITY)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_changed_domains_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(CHANGED_DOMAINS_WITH_CURSOR_URL, WORKSPACE_ID, CURSOR_BEFORE_EVERY_ACTIVITY)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private List<String> retrieveChangedDomains(String accountId, String cursor) {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(CHANGED_DOMAINS_WITH_CURSOR_URL, WORKSPACE_ID, cursor)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return readJson(result).read("$.data.changedDomains");
    }

    private WorkspaceActivityFilterRequest buildFilterRequest(List<String> projectIdList, List<String> taskIds) {
        WorkspaceActivityFilterRequest request = new WorkspaceActivityFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectIdList(projectIdList);
        request.setTaskIds(taskIds);
        return request;
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

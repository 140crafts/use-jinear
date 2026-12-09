package co.jinear.core.controller.team;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.request.team.InitializeTeamWorkflowStatusRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamWorkflowStatusListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/team_workflow_status_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/team_workflow_status_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TeamWorkflowStatusControllerIT extends BaseIT {

    private static final String WORKFLOW_STATUS_BASE_URL = "/v1/team/workflow-status";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String TEAM_ID = "it-team";
    private static final String BACKLOG_STATUS_ID = "it-status-backlog";
    private static final String STARTED_STATUS_ID = "it-status-started";
    private static final String IN_REVIEW_STATUS_ID = "it-status-in-review";
    private static final String OUTSIDER_STARTED_STATUS_ID = "it-outsider-status-started";
    private static final String CANNOT_REMOVE_LAST_ERROR_CODE = "14020";
    private static final String REORDER_LIST_MISMATCH_ERROR_CODE = "14022";
    private static final String STATUS_ORDER_QUERY = "SELECT \"order\" FROM team_workflow_status WHERE team_workflow_status_id = ?";
    private static final String STATUS_NAME_QUERY = "SELECT name FROM team_workflow_status WHERE team_workflow_status_id = ?";
    private static final String STATUS_PASSIVE_ID_QUERY = "SELECT passive_id FROM team_workflow_status WHERE team_workflow_status_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_team_workflow_statuses_grouped_and_ordered() {
        EntityExchangeResult<TeamWorkflowStatusListingResponse> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/list", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TeamWorkflowStatusListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<TeamWorkflowStateGroup, List<TeamWorkflowStatusDto>> groupedStatuses = result.getResponseBody().getGroupedTeamWorkflowStatusListDto().getGroupedTeamWorkflowStatuses();
        assertThat(groupedStatuses).containsOnlyKeys(TeamWorkflowStateGroup.values());
        List<String> startedStatusIds = groupedStatuses.get(TeamWorkflowStateGroup.STARTED).stream()
                .map(TeamWorkflowStatusDto::getTeamWorkflowStatusId)
                .toList();
        assertThat(startedStatusIds).containsExactly(STARTED_STATUS_ID, IN_REVIEW_STATUS_ID);
    }

    @Test
    void should_refuse_workflow_status_listing_when_account_has_no_team_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/list", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_workflow_status_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/list", TEAM_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_add_workflow_status_at_the_end_of_its_group() {
        InitializeTeamWorkflowStatusRequest request = buildInitializeRequest(TeamWorkflowStateGroup.STARTED, "QA");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> storedStatus = jdbcTemplate.queryForMap("SELECT workspace_id, workflow_state_group, \"order\" FROM team_workflow_status WHERE team_id = ? AND name = ?", TEAM_ID, "QA");
        assertThat(storedStatus.get("workspace_id")).isEqualTo("it-workspace");
        assertThat(storedStatus.get("workflow_state_group")).isEqualTo(TeamWorkflowStateGroup.STARTED.name());
        assertThat(storedStatus.get("order")).isEqualTo(2);
    }

    @Test
    void should_refuse_adding_workflow_status_when_account_is_not_team_admin() {
        InitializeTeamWorkflowStatusRequest request = buildInitializeRequest(TeamWorkflowStateGroup.STARTED, "QA");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer statusCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM team_workflow_status WHERE team_id = ? AND name = ?", Integer.class, TEAM_ID, "QA");
        assertThat(statusCount).isZero();
    }

    @Test
    void should_refuse_adding_workflow_status_when_name_is_blank() {
        InitializeTeamWorkflowStatusRequest request = buildInitializeRequest(TeamWorkflowStateGroup.STARTED, " ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_rename_workflow_status() {
        TeamWorkflowStatusNameChangeRequest request = new TeamWorkflowStatusNameChangeRequest();
        request.setName("Code Review");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/{teamWorkflowStatusId}", TEAM_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String name = jdbcTemplate.queryForObject(STATUS_NAME_QUERY, String.class, IN_REVIEW_STATUS_ID);
        assertThat(name).isEqualTo("Code Review");
    }

    @Test
    void should_refuse_renaming_workflow_status_of_another_team() {
        TeamWorkflowStatusNameChangeRequest request = new TeamWorkflowStatusNameChangeRequest();
        request.setName("Hijacked");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/{teamWorkflowStatusId}", TEAM_ID, OUTSIDER_STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        String name = jdbcTemplate.queryForObject(STATUS_NAME_QUERY, String.class, OUTSIDER_STARTED_STATUS_ID);
        assertThat(name).isEqualTo("Started");
    }

    @Test
    void should_swap_order_of_two_workflow_statuses() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/change-order/{teamWorkflowStatusId}/with/{replaceWithTeamWorkflowStatusId}", TEAM_ID, STARTED_STATUS_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(readOrder(STARTED_STATUS_ID)).isEqualTo(1);
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isZero();
    }

    @Test
    void should_refuse_swapping_order_with_workflow_status_of_another_team() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/change-order/{teamWorkflowStatusId}/with/{replaceWithTeamWorkflowStatusId}", TEAM_ID, STARTED_STATUS_ID, OUTSIDER_STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(readOrder(STARTED_STATUS_ID)).isZero();
    }

    @Test
    void should_reorder_workflow_statuses_of_a_group() {
        TeamWorkflowStatusReorderRequest request = buildReorderRequest(List.of(IN_REVIEW_STATUS_ID, STARTED_STATUS_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/reorder", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isZero();
        assertThat(readOrder(STARTED_STATUS_ID)).isEqualTo(1);
    }

    @Test
    void should_refuse_reorder_when_list_does_not_match_the_group() {
        TeamWorkflowStatusReorderRequest request = buildReorderRequest(List.of(IN_REVIEW_STATUS_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/reorder", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(REORDER_LIST_MISMATCH_ERROR_CODE);
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isEqualTo(1);
    }

    @Test
    void should_refuse_reorder_when_list_is_empty() {
        TeamWorkflowStatusReorderRequest request = buildReorderRequest(List.of());

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/reorder", TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_remove_workflow_status_and_close_the_order_gap() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/{teamWorkflowStatusId}", TEAM_ID, STARTED_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject(STATUS_PASSIVE_ID_QUERY, String.class, STARTED_STATUS_ID);
        assertThat(passiveId).isNotNull();
        assertThat(readOrder(IN_REVIEW_STATUS_ID)).isZero();
    }

    @Test
    void should_refuse_removing_the_last_workflow_status_of_a_group() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/{teamWorkflowStatusId}", TEAM_ID, BACKLOG_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CANNOT_REMOVE_LAST_ERROR_CODE);
        String passiveId = jdbcTemplate.queryForObject(STATUS_PASSIVE_ID_QUERY, String.class, BACKLOG_STATUS_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_removing_workflow_status_when_account_is_not_team_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(WORKFLOW_STATUS_BASE_URL + "/{teamId}/{teamWorkflowStatusId}", TEAM_ID, IN_REVIEW_STATUS_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        String passiveId = jdbcTemplate.queryForObject(STATUS_PASSIVE_ID_QUERY, String.class, IN_REVIEW_STATUS_ID);
        assertThat(passiveId).isNull();
    }

    private InitializeTeamWorkflowStatusRequest buildInitializeRequest(TeamWorkflowStateGroup workflowStateGroup, String name) {
        InitializeTeamWorkflowStatusRequest request = new InitializeTeamWorkflowStatusRequest();
        request.setWorkflowStateGroup(workflowStateGroup);
        request.setName(name);
        return request;
    }

    private TeamWorkflowStatusReorderRequest buildReorderRequest(List<String> orderedTeamWorkflowStatusIds) {
        TeamWorkflowStatusReorderRequest request = new TeamWorkflowStatusReorderRequest();
        request.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        request.setOrderedTeamWorkflowStatusIds(orderedTeamWorkflowStatusIds);
        return request;
    }

    private Integer readOrder(String teamWorkflowStatusId) {
        return jdbcTemplate.queryForObject(STATUS_ORDER_QUERY, Integer.class, teamWorkflowStatusId);
    }
}

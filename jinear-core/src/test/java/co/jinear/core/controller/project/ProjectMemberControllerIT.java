package co.jinear.core.controller.project;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.project.AddProjectMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.CurrentAccountProjectMembershipsResponse;
import co.jinear.core.service.project.member.ProjectMemberOrderService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/project_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/project_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class ProjectMemberControllerIT extends BaseIT {

    private static final String PROJECT_MEMBER_BASE_URL = "/v1/project/member";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String PRIVATE_PROJECT_ID = "it-project-private";
    private static final String OPEN_PROJECT_ID = "it-project-open";
    private static final String ARCHIVED_PROJECT_ID = "it-project-archived";
    private static final String OWNER_PROJECT_MEMBER_ID = "it-project-member-owner";
    private static final String MEMBER_PROJECT_MEMBER_ID = "it-project-member-member";
    private static final String UNKNOWN_ERROR_CODE = "99999";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String ACTIVE_MEMBERSHIP_QUERY = "SELECT project_member_id, workspace_id, role FROM project_member WHERE project_id = ? AND account_id = ? AND passive_id IS NULL";
    private static final String ACTIVE_MEMBERSHIP_COUNT_QUERY = "SELECT COUNT(*) FROM project_member WHERE project_id = ? AND account_id = ? AND passive_id IS NULL";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ORDER_OUT_OF_RANGE_ERROR_CODE = "14023";
    private static final String NUMBER_MEMBERSHIP_SQL = "UPDATE project_member SET \"order\" = ? WHERE account_id = ? AND project_id = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    @Autowired
    private ProjectMemberService projectMemberService;

    @Autowired
    private ProjectMemberOrderService projectMemberOrderService;

    @Test
    void should_add_project_member_when_account_is_workspace_owner() {
        AddProjectMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_PROJECT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> membership = jdbcTemplate.queryForMap(ACTIVE_MEMBERSHIP_QUERY, PRIVATE_PROJECT_ID, MEMBER_ACCOUNT_ID);
        assertThat(membership.get("workspace_id")).isEqualTo(WORKSPACE_ID);
        assertThat(membership.get("role")).isEqualTo(ProjectMemberRoleType.MEMBER.getValue());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_ADDED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PRIVATE_PROJECT_ID)
                .containsEntry("task_id", null)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_refuse_adding_project_member_when_account_is_not_project_admin() {
        AddProjectMemberRequest request = buildAddRequest(OUTSIDER_ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countActiveMemberships(PROJECT_ID, OUTSIDER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_adding_project_member_to_archived_project() {
        AddProjectMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, ARCHIVED_PROJECT_ID, ProjectMemberRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countActiveMemberships(ARCHIVED_PROJECT_ID, MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_adding_project_member_when_role_is_missing() {
        AddProjectMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_PROJECT_ID, null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_kick_project_member_when_account_is_project_admin() {
        EntityExchangeResult<BaseResponse> kickResult = restTestClient.delete()
                .uri(PROJECT_MEMBER_BASE_URL + "/{projectMemberId}", MEMBER_PROJECT_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<JsonNode> listingResult = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/list/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(kickResult.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM project_member WHERE project_member_id = ?", String.class, MEMBER_PROJECT_MEMBER_ID);
        assertThat(passiveId).isNotNull();
        List<String> accountIds = readJson(listingResult).read("$.data.content[*].accountId");
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "MEMBER")
                .containsEntry("new_state", null);
    }

    @Test
    void should_refuse_kicking_project_member_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(PROJECT_MEMBER_BASE_URL + "/{projectMemberId}", OWNER_PROJECT_MEMBER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(countActiveMemberships(PROJECT_ID, OWNER_ACCOUNT_ID)).isEqualTo(1);
    }

    @Test
    void should_join_on_demand_project_as_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL + "/join/{projectId}", OPEN_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> membership = jdbcTemplate.queryForMap(ACTIVE_MEMBERSHIP_QUERY, OPEN_PROJECT_ID, MEMBER_ACCOUNT_ID);
        assertThat(membership.get("role")).isEqualTo(ProjectMemberRoleType.MEMBER.getValue());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_JOINED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", OPEN_PROJECT_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_refuse_joining_admin_managed_project_when_account_is_workspace_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL + "/join/{projectId}", PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countActiveMemberships(PRIVATE_PROJECT_ID, MEMBER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_joining_project_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL + "/join/{projectId}", OPEN_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countActiveMemberships(OPEN_PROJECT_ID, OUTSIDER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_leave_project() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(PROJECT_MEMBER_BASE_URL + "/leave/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(countActiveMemberships(PROJECT_ID, MEMBER_ACCOUNT_ID)).isZero();
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, MEMBER_ACCOUNT_ID, "PROJECT_MEMBER_LEFT");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", "MEMBER")
                .containsEntry("new_state", null);
    }

    @Test
    void should_return_not_found_when_leaving_project_account_is_not_member_of() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(PROJECT_MEMBER_BASE_URL + "/leave/{projectId}", PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_list_project_members_with_account_details() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/list/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> accountIds = body.read("$.data.content[*].accountId");
        List<String> emails = body.read("$.data.content[*].account.email");
        List<String> roles = body.read("$.data.content[*].role");
        assertThat(accountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(emails).containsExactlyInAnyOrder("owner@jinear.test", "member@jinear.test");
        assertThat(roles).containsExactlyInAnyOrder(ProjectMemberRoleType.ADMIN.name(), ProjectMemberRoleType.MEMBER.name());
    }

    @Test
    void should_list_members_of_admin_managed_project_for_workspace_owner_outside_the_project() {
        AddProjectMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_PROJECT_ID, ProjectMemberRoleType.ADMIN);
        restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus()
                .isOk();
        restTestClient.delete()
                .uri(PROJECT_MEMBER_BASE_URL + "/{projectMemberId}", "it-project-member-owner-in-private")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectStatus()
                .isOk();

        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/list/{projectId}", PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = readJson(result).read("$.data.content[*].accountId");
        assertThat(accountIds).containsExactly(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_project_member_listing_when_account_has_no_project_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/list/{projectId}", PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_project_member_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/list/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_project_memberships_of_account_in_workspace() {
        EntityExchangeResult<CurrentAccountProjectMembershipsResponse> result = retrieveMembershipsOfOwner();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> projectIds = result.getResponseBody().getCurrentAccountProjectMembershipDtoList().stream()
                .map(ProjectMemberDto::getProjectId)
                .toList();
        assertThat(projectIds).containsExactlyInAnyOrder(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);
    }

    @Test
    void should_refuse_project_memberships_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_move_project_down_and_up_only_for_current_account() {
        numberMembershipsOfOwner(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);

        EntityExchangeResult<BaseResponse> moveDownResult = changeMembershipOrderOfOwner(PROJECT_ID, 2);

        assertThat(moveDownResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveProjectIdsOfOwnerInOrder()).containsExactly(PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, PROJECT_ID, ARCHIVED_PROJECT_ID);

        EntityExchangeResult<BaseResponse> moveUpResult = changeMembershipOrderOfOwner(ARCHIVED_PROJECT_ID, 0);

        assertThat(moveUpResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveProjectIdsOfOwnerInOrder()).containsExactly(ARCHIVED_PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, PROJECT_ID);
        Integer numberedRowsOfOtherMember = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_member WHERE account_id = ? AND \"order\" IS NOT NULL", Integer.class, MEMBER_ACCOUNT_ID);
        assertThat(numberedRowsOfOtherMember).isZero();
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_order_after_last_membership() {
        numberMembershipsOfOwner(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = changeMembershipOrderOfOwner(PROJECT_ID, 4);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ORDER_OUT_OF_RANGE_ERROR_CODE);
        assertThat(retrieveProjectIdsOfOwnerInOrder()).containsExactly(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);
    }

    @Test
    void should_list_starred_project_first_and_keep_its_order() {
        numberMembershipsOfOwner(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_MEMBER_BASE_URL + "/star/{projectId}", OPEN_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<CurrentAccountProjectMembershipDto> memberships = retrieveMembershipsOfOwner().getResponseBody().getCurrentAccountProjectMembershipDtoList();
        assertThat(memberships).extracting(ProjectMemberDto::getProjectId).containsExactly(OPEN_PROJECT_ID, PROJECT_ID, PRIVATE_PROJECT_ID, ARCHIVED_PROJECT_ID);
        assertThat(memberships).extracting(CurrentAccountProjectMembershipDto::getIsStarred).containsExactly(true, false, false, false);
        assertThat(memberships).extracting(CurrentAccountProjectMembershipDto::getOrder).containsExactly(2, 0, 1, 3);
    }

    @Test
    void should_place_new_membership_after_other_memberships_of_account() {
        jdbcTemplate.update(NUMBER_MEMBERSHIP_SQL, 5, MEMBER_ACCOUNT_ID, PROJECT_ID);
        AddProjectMemberRequest request = buildAddRequest(MEMBER_ACCOUNT_ID, PRIVATE_PROJECT_ID, ProjectMemberRoleType.MEMBER);

        restTestClient.post()
                .uri(PROJECT_MEMBER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        Integer order = jdbcTemplate.queryForObject("SELECT \"order\" FROM project_member WHERE account_id = ? AND project_id = ?", Integer.class, MEMBER_ACCOUNT_ID, PRIVATE_PROJECT_ID);
        assertThat(order).isEqualTo(6);
    }

    @Test
    void should_unstar_project() {
        jdbcTemplate.update("UPDATE project_member SET is_starred = true WHERE account_id = ? AND project_id = ?", OWNER_ACCOUNT_ID, PROJECT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(PROJECT_MEMBER_BASE_URL + "/star/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Boolean isStarred = jdbcTemplate.queryForObject("SELECT is_starred FROM project_member WHERE account_id = ? AND project_id = ?", Boolean.class, OWNER_ACCOUNT_ID, PROJECT_ID);
        assertThat(isStarred).isFalse();
    }

    @Test
    void should_keep_order_that_another_request_saves_while_star_changes() {
        numberMembershipsOfOwner(PROJECT_ID, PRIVATE_PROJECT_ID, OPEN_PROJECT_ID, ARCHIVED_PROJECT_ID);
        TransactionTemplate requestTransaction = new TransactionTemplate(transactionManager);
        TransactionTemplate otherRequestTransaction = new TransactionTemplate(transactionManager);
        otherRequestTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        requestTransaction.executeWithoutResult(status -> {
            projectMemberRetrieveService.retrieveEntity(OWNER_ACCOUNT_ID, PROJECT_ID);
            otherRequestTransaction.executeWithoutResult(otherStatus -> projectMemberOrderService.changeOrder(OWNER_ACCOUNT_ID, PROJECT_ID, 3));
            projectMemberService.changeStarOfProjectMembership(OWNER_ACCOUNT_ID, PROJECT_ID, true);
        });

        Map<String, Object> membership = jdbcTemplate.queryForMap("SELECT is_starred, \"order\" FROM project_member WHERE account_id = ? AND project_id = ?", OWNER_ACCOUNT_ID, PROJECT_ID);
        assertThat(membership).containsEntry("is_starred", true).containsEntry("order", 3);
    }

    @Test
    void should_refuse_star_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(PROJECT_MEMBER_BASE_URL + "/star/{projectId}", PRIVATE_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus().is4xxClientError()).isTrue();
    }

    @Test
    void should_not_show_star_to_other_members_of_project() {
        jdbcTemplate.update("UPDATE project_member SET is_starred = true WHERE account_id = ? AND project_id = ?", OWNER_ACCOUNT_ID, PROJECT_ID);

        EntityExchangeResult<String> result = restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/list/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody()).contains(OWNER_ACCOUNT_ID).doesNotContain("isStarred");
    }

    private void numberMembershipsOfOwner(String... projectIdsInOrder) {
        for (int order = 0; order < projectIdsInOrder.length; order++) {
            jdbcTemplate.update(NUMBER_MEMBERSHIP_SQL, order, OWNER_ACCOUNT_ID, projectIdsInOrder[order]);
        }
    }

    private EntityExchangeResult<BaseResponse> changeMembershipOrderOfOwner(String projectId, int newOrder) {
        return restTestClient.put()
                .uri(PROJECT_MEMBER_BASE_URL + "/memberships/{projectId}/change-order?newOrder={newOrder}", projectId, newOrder)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private List<String> retrieveProjectIdsOfOwnerInOrder() {
        return retrieveMembershipsOfOwner().getResponseBody().getCurrentAccountProjectMembershipDtoList().stream()
                .map(ProjectMemberDto::getProjectId)
                .toList();
    }

    private EntityExchangeResult<CurrentAccountProjectMembershipsResponse> retrieveMembershipsOfOwner() {
        return restTestClient.get()
                .uri(PROJECT_MEMBER_BASE_URL + "/memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(CurrentAccountProjectMembershipsResponse.class)
                .returnResult();
    }

    private AddProjectMemberRequest buildAddRequest(String accountId, String projectId, ProjectMemberRoleType role) {
        AddProjectMemberRequest request = new AddProjectMemberRequest();
        request.setAccountId(accountId);
        request.setProjectId(projectId);
        request.setRole(role);
        return request;
    }

    private Integer countActiveMemberships(String projectId, String accountId) {
        return jdbcTemplate.queryForObject(ACTIVE_MEMBERSHIP_COUNT_QUERY, Integer.class, projectId, accountId);
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

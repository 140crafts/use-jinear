package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationInfoDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import co.jinear.core.model.request.workspace.WorkspaceMemberInvitationRespondRequest;
import co.jinear.core.model.request.workspace.WorkspaceMemberInviteRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceInvitationInfoResponse;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_invitation_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/workspace_invitation_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class WorkspaceMemberInvitationControllerIT extends BaseIT {

    private static final String INVITATION_BASE_URL = "/v1/workspace/member/invitation";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OUTSIDER_EMAIL = "outsider@jinear.test";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OUTSIDER_PROJECT_ID = "it-project-outsider";
    private static final String GUEST_INVITATION_ID = "it-invitation-guest";
    private static final String GUEST_EMAIL = "guest@jinear.test";
    private static final String GUEST_INVITATION_TOKEN = "it-unique-token-guest";
    private static final String UNKNOWN_ERROR_CODE = "99999";
    private static final String ACTIVE_INVITATION_EXISTS_ERROR_CODE = "14007";
    private static final String ACCOUNT_ALREADY_MEMBER_ERROR_CODE = "14008";
    private static final String EXCEEDS_TIER_LIMITS_ERROR_CODE = "14100";
    private static final String INVITATION_TOKEN_QUERY = "SELECT t.unique_token FROM token t JOIN workspace_invitation wi ON t.related_object = wi.workspace_invitation_id WHERE wi.workspace_id = ? AND wi.email = ?";
    private static final String INVITATION_STATUS_QUERY = "SELECT status FROM workspace_invitation WHERE workspace_invitation_id = ?";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_active_invitations_of_workspace() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/list/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> invitationIds = body.read("$.data.content[*].workspaceInvitationId");
        List<String> emails = body.read("$.data.content[*].email");
        List<String> statuses = body.read("$.data.content[*].status");
        assertThat(invitationIds).containsExactly(GUEST_INVITATION_ID);
        assertThat(emails).containsExactly(GUEST_EMAIL);
        assertThat(statuses).containsExactly(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER.name());
    }

    @Test
    void should_refuse_invitation_listing_when_account_is_not_workspace_admin_or_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/list/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
    }

    @Test
    void should_refuse_invitation_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/list/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_invite_existing_account_by_email_with_a_valid_token() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, OUTSIDER_EMAIL, WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> invitation = jdbcTemplate.queryForMap("SELECT workspace_invitation_id, account_id, invited_by, initial_project_id, for_role, status FROM workspace_invitation WHERE workspace_id = ? AND email = ?", WORKSPACE_ID, OUTSIDER_EMAIL);
        assertThat(invitation.get("account_id")).isEqualTo(OUTSIDER_ACCOUNT_ID);
        assertThat(invitation.get("invited_by")).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(invitation.get("initial_project_id")).isEqualTo(PROJECT_ID);
        assertThat(invitation.get("for_role")).isEqualTo(WorkspaceAccountRoleType.MEMBER.getValue());
        assertThat(invitation.get("status")).isEqualTo(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER.getValue());
        Long expiresAt = jdbcTemplate.queryForObject("SELECT expires_at FROM token WHERE related_object = ? AND token_type = 'WORKSPACE_INVITATION'", Long.class, invitation.get("workspace_invitation_id"));
        assertThat(expiresAt).isGreaterThan(System.currentTimeMillis());
    }

    @Test
    void should_accept_invitation_and_join_workspace_and_initial_project() {
        WorkspaceMemberInviteRequest inviteRequest = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, OUTSIDER_EMAIL, WorkspaceAccountRoleType.ADMIN);
        restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(inviteRequest)
                .exchange()
                .expectStatus()
                .isOk();
        String invitationToken = jdbcTemplate.queryForObject(INVITATION_TOKEN_QUERY, String.class, WORKSPACE_ID, OUTSIDER_EMAIL);
        WorkspaceMemberInvitationRespondRequest respondRequest = buildRespondRequest(invitationToken, Boolean.TRUE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL + "/respond")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(respondRequest)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String workspaceRole = jdbcTemplate.queryForObject("SELECT role FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL", String.class, WORKSPACE_ID, OUTSIDER_ACCOUNT_ID);
        assertThat(workspaceRole).isEqualTo(WorkspaceAccountRoleType.ADMIN.name());
        Integer projectMembershipCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_member WHERE project_id = ? AND account_id = ? AND passive_id IS NULL", Integer.class, PROJECT_ID, OUTSIDER_ACCOUNT_ID);
        assertThat(projectMembershipCount).isEqualTo(1);
        Integer invitationStatus = jdbcTemplate.queryForObject("SELECT status FROM workspace_invitation WHERE workspace_id = ? AND email = ?", Integer.class, WORKSPACE_ID, OUTSIDER_EMAIL);
        assertThat(invitationStatus).isEqualTo(WorkspaceInvitationStatusType.ACCEPTED.getValue());
        Map<String, Object> displayPreference = jdbcTemplate.queryForMap("SELECT preferred_workspace_id, preferred_project_id FROM workspace_display_preference WHERE account_id = ? AND passive_id IS NULL", OUTSIDER_ACCOUNT_ID);
        assertThat(displayPreference.get("preferred_workspace_id")).isEqualTo(WORKSPACE_ID);
        assertThat(displayPreference.get("preferred_project_id")).isEqualTo(PROJECT_ID);
        Map<String, Object> workspaceMemberActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, OUTSIDER_ACCOUNT_ID, "WORKSPACE_MEMBER_JOINED");
        assertThat(workspaceMemberActivity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", OUTSIDER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OUTSIDER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "ADMIN");
        Map<String, Object> projectMemberActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, OUTSIDER_ACCOUNT_ID, "PROJECT_MEMBER_JOINED");
        assertThat(projectMemberActivity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", OUTSIDER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OUTSIDER_ACCOUNT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_accept_invitation_without_session_and_write_activities_without_session_id() {
        WorkspaceMemberInvitationRespondRequest request = buildRespondRequest(GUEST_INVITATION_TOKEN, Boolean.TRUE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL + "/respond")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String guestAccountId = jdbcTemplate.queryForObject("SELECT account_id FROM account WHERE email = ?", String.class, GUEST_EMAIL);
        Map<String, Object> workspaceMemberActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, guestAccountId, "WORKSPACE_MEMBER_JOINED");
        assertThat(workspaceMemberActivity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", guestAccountId)
                .containsEntry("performed_by_session_id", null)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
        Map<String, Object> projectMemberActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, guestAccountId, "PROJECT_MEMBER_JOINED");
        assertThat(projectMemberActivity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("performed_by", guestAccountId)
                .containsEntry("performed_by_session_id", null)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "MEMBER");
    }

    @Test
    void should_retrieve_invitation_info_by_token_without_session() {
        EntityExchangeResult<WorkspaceInvitationInfoResponse> result = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/info/{token}", GUEST_INVITATION_TOKEN)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(WorkspaceInvitationInfoResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        WorkspaceInvitationInfoDto workspaceInvitationInfoDto = result.getResponseBody().getWorkspaceInvitationInfoDto();
        assertThat(workspaceInvitationInfoDto.getWorkspaceDto().getTitle()).isEqualTo("Jinear IT");
        assertThat(workspaceInvitationInfoDto.getWorkspaceDto().getUsername()).isEqualTo("jinear-it");
        assertThat(workspaceInvitationInfoDto.getAccountDto().getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(workspaceInvitationInfoDto.getAccountDto().getUsername()).isEqualTo("owner");
        assertThat(workspaceInvitationInfoDto.getInvitationDto().getWorkspaceInvitationId()).isEqualTo(GUEST_INVITATION_ID);
        assertThat(workspaceInvitationInfoDto.getInvitationDto().getEmail()).isEqualTo(GUEST_EMAIL);
    }

    @Test
    void should_return_not_found_when_invitation_token_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/info/{token}", "no-such-token")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_decline_invitation_without_session() {
        WorkspaceMemberInvitationRespondRequest request = buildRespondRequest(GUEST_INVITATION_TOKEN, Boolean.FALSE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL + "/respond")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer invitationStatus = jdbcTemplate.queryForObject(INVITATION_STATUS_QUERY, Integer.class, GUEST_INVITATION_ID);
        assertThat(invitationStatus).isEqualTo(WorkspaceInvitationStatusType.DECLINED.getValue());
        Integer workspaceMemberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE workspace_id = ?", Integer.class, WORKSPACE_ID);
        assertThat(workspaceMemberCount).isEqualTo(2);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_invitation_response_when_session_email_is_not_the_invited_email() {
        WorkspaceMemberInvitationRespondRequest request = buildRespondRequest(GUEST_INVITATION_TOKEN, Boolean.TRUE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL + "/respond")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer invitationStatus = jdbcTemplate.queryForObject(INVITATION_STATUS_QUERY, Integer.class, GUEST_INVITATION_ID);
        assertThat(invitationStatus).isEqualTo(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER.getValue());
    }

    @Test
    void should_refuse_invitation_response_when_accepted_is_missing() {
        WorkspaceMemberInvitationRespondRequest request = buildRespondRequest(GUEST_INVITATION_TOKEN, null);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL + "/respond")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_delete_invitation_and_invalidate_its_token() {
        EntityExchangeResult<Void> deleteResult = restTestClient.delete()
                .uri(INVITATION_BASE_URL + "/{invitationId}", GUEST_INVITATION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(Void.class)
                .returnResult();
        EntityExchangeResult<JsonNode> listingResult = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/list/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> infoResult = restTestClient.get()
                .uri(INVITATION_BASE_URL + "/info/{token}", GUEST_INVITATION_TOKEN)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> invitationIds = readJson(listingResult).read("$.data.content[*].workspaceInvitationId");
        assertThat(invitationIds).isEmpty();
        assertThat(infoResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_invitation_deletion_when_account_is_not_workspace_admin_or_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(INVITATION_BASE_URL + "/{invitationId}", GUEST_INVITATION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_invitation WHERE workspace_invitation_id = ?", String.class, GUEST_INVITATION_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_invite_when_account_is_not_workspace_admin_or_owner() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, "new@jinear.test", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countInvitations(WORKSPACE_ID, "new@jinear.test")).isZero();
    }

    @Test
    void should_refuse_invite_when_active_invitation_exists_for_email() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, GUEST_EMAIL, WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ACTIVE_INVITATION_EXISTS_ERROR_CODE);
        assertThat(countInvitations(WORKSPACE_ID, GUEST_EMAIL)).isEqualTo(1);
    }

    @Test
    void should_refuse_invite_when_active_invitation_exists_for_email_in_other_letter_case_with_spaces() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, " GUEST@Jinear.test ", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ACTIVE_INVITATION_EXISTS_ERROR_CODE);
        Integer invitationCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_invitation WHERE workspace_id = ? AND LOWER(TRIM(email)) = ?", Integer.class, WORKSPACE_ID, GUEST_EMAIL);
        assertThat(invitationCount).isEqualTo(1);
    }

    @Test
    void should_store_invited_email_in_lower_case_without_spaces() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, "  New@Jinear.TEST ", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(countInvitations(WORKSPACE_ID, "new@jinear.test")).isEqualTo(1);
    }

    @Test
    void should_refuse_invite_when_account_is_already_workspace_member() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, "member@jinear.test", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ACCOUNT_ALREADY_MEMBER_ERROR_CODE);
        assertThat(countInvitations(WORKSPACE_ID, "member@jinear.test")).isZero();
    }

    @Test
    void should_refuse_invite_for_owner_role() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, "new@jinear.test", WorkspaceAccountRoleType.OWNER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(countInvitations(WORKSPACE_ID, "new@jinear.test")).isZero();
    }

    @Test
    void should_refuse_invite_when_basic_workspace_reached_member_limit() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(OUTSIDER_WORKSPACE_ID, OUTSIDER_PROJECT_ID, "new@jinear.test", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(EXCEEDS_TIER_LIMITS_ERROR_CODE);
        assertThat(countInvitations(OUTSIDER_WORKSPACE_ID, "new@jinear.test")).isZero();
    }

    @Test
    void should_refuse_invite_when_email_is_blank() {
        WorkspaceMemberInviteRequest request = buildInviteRequest(WORKSPACE_ID, PROJECT_ID, "", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(INVITATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private WorkspaceMemberInviteRequest buildInviteRequest(String workspaceId, String initialProjectId, String email, WorkspaceAccountRoleType forRole) {
        WorkspaceMemberInviteRequest request = new WorkspaceMemberInviteRequest();
        request.setWorkspaceId(workspaceId);
        request.setInitialProjectId(initialProjectId);
        request.setEmail(email);
        request.setForRole(forRole);
        return request;
    }

    private WorkspaceMemberInvitationRespondRequest buildRespondRequest(String token, Boolean accepted) {
        WorkspaceMemberInvitationRespondRequest request = new WorkspaceMemberInvitationRespondRequest();
        request.setToken(token);
        request.setAccepted(accepted);
        return request;
    }

    private Integer countInvitations(String workspaceId, String email) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_invitation WHERE workspace_id = ? AND email = ?", Integer.class, workspaceId, email);
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

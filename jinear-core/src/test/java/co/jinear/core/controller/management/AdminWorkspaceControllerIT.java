package co.jinear.core.controller.management;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.management.AdminWorkspaceInitializeRequest;
import co.jinear.core.model.request.management.AdminWorkspaceMemberAddRequest;
import co.jinear.core.model.request.workspace.WorkspaceTitleUpdateRequest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/admin_account_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/admin_account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AdminWorkspaceControllerIT extends BaseIT {

    private static final String WORKSPACE_LIST_URL = "/v1/admin/workspace/list?page={page}";
    private static final String WORKSPACE_BASE_URL = "/v1/admin/workspace";
    private static final String WORKSPACE_TITLE_URL = "/v1/admin/workspace/{workspaceId}/title";
    private static final String WORKSPACE_TIER_URL = "/v1/admin/workspace/{workspaceId}/tier/{workspaceTier}";
    private static final String WORKSPACE_URL = "/v1/admin/workspace/{workspaceId}";
    private static final String WORKSPACE_MEMBER_LIST_URL = "/v1/admin/workspace/{workspaceId}/member/list?page={page}";
    private static final String WORKSPACE_MEMBER_URL = "/v1/admin/workspace/{workspaceId}/member";
    private static final String WORKSPACE_MEMBER_REMOVE_URL = "/v1/admin/workspace/{workspaceId}/member/{workspaceMemberId}";
    private static final String ADMIN_ACCOUNT_ID = "it-account-admin";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OWNER_WORKSPACE_MEMBER_ID = "it-workspace-member-owner";
    private static final String MEMBER_WORKSPACE_MEMBER_ID = "it-workspace-member-member";
    private static final String UNKNOWN_ID = "it-unknown";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String LAST_OWNER_ERROR_CODE = "14009";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_all_workspaces_for_admin() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        List<String> workspaceIds = page.path("content").valueStream()
                .map(workspace -> workspace.path("workspaceId").asString())
                .toList();
        assertThat(workspaceIds).containsExactlyInAnyOrder(WORKSPACE_ID, OUTSIDER_WORKSPACE_ID);
        assertThat(page.path("totalElements").asLong()).isEqualTo(2L);
    }

    @Test
    void should_list_empty_page_after_the_last_workspace_for_admin() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), 3);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("data").path("content").size()).isZero();
    }

    @Test
    void should_refuse_workspace_listing_for_non_admin() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_LIST_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), 0);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_workspace_listing_without_session() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_LIST_URL, buildGuestHeaders(), 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_initialize_workspace_for_the_given_owner() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Created By Admin", "created-by-admin", OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        JsonNode workspace = result.getResponseBody().path("data");
        String createdWorkspaceId = workspace.path("workspaceId").asString();
        assertThat(createdWorkspaceId).isNotBlank();
        assertThat(workspace.path("title").asString()).isEqualTo("Created By Admin");
        assertThat(workspace.path("username").asString()).isEqualTo("created-by-admin");
        assertThat(workspace.path("tier").asString()).isEqualTo("BASIC");
        String ownerRole = jdbcTemplate.queryForObject("SELECT role FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL", String.class, createdWorkspaceId, OUTSIDER_ACCOUNT_ID);
        Integer projectCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project WHERE workspace_id = ?", Integer.class, createdWorkspaceId);
        Integer notebookCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM notebook WHERE workspace_id = ?", Integer.class, createdWorkspaceId);
        assertThat(ownerRole).isEqualTo("OWNER");
        assertThat(projectCount).isEqualTo(1);
        assertThat(notebookCount).isEqualTo(1);
    }

    @Test
    void should_append_random_text_to_handle_when_it_is_already_used() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Handle Collision", "jinear-it", OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String username = result.getResponseBody().path("data").path("username").asString();
        assertThat(username).startsWith("jinear-it").isNotEqualTo("jinear-it");
    }

    @Test
    void should_refuse_workspace_initialization_when_owner_does_not_exist() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Created By Admin", "created-by-admin", UNKNOWN_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
        Integer workspaceCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace", Integer.class);
        assertThat(workspaceCount).isEqualTo(2);
    }

    @Test
    void should_refuse_workspace_initialization_when_title_is_blank() {
        AdminWorkspaceInitializeRequest request = initializeRequest("", "created-by-admin", OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_workspace_initialization_when_handle_is_shorter_than_three_characters() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Created By Admin", "ab", OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_workspace_initialization_when_owner_account_id_is_blank() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Created By Admin", "created-by-admin", "");

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_workspace_initialization_for_non_admin() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Created By Admin", "created-by-admin", OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer workspaceCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace", Integer.class);
        assertThat(workspaceCount).isEqualTo(2);
    }

    @Test
    void should_refuse_workspace_initialization_without_session() {
        AdminWorkspaceInitializeRequest request = initializeRequest("Created By Admin", "created-by-admin", OUTSIDER_ACCOUNT_ID);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_BASE_URL, buildGuestHeaders(), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_workspace_title_for_admin() {
        WorkspaceTitleUpdateRequest request = titleRequest("Renamed By Admin");

        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TITLE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String title = jdbcTemplate.queryForObject("SELECT title FROM workspace WHERE workspace_id = ?", String.class, WORKSPACE_ID);
        assertThat(title).isEqualTo("Renamed By Admin");
    }

    @Test
    void should_refuse_title_update_when_workspace_does_not_exist() {
        WorkspaceTitleUpdateRequest request = titleRequest("Renamed By Admin");

        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TITLE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_title_update_when_title_is_blank() {
        WorkspaceTitleUpdateRequest request = titleRequest(" ");

        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TITLE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_title_update_for_non_admin() {
        WorkspaceTitleUpdateRequest request = titleRequest("Renamed By Owner");

        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TITLE_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String title = jdbcTemplate.queryForObject("SELECT title FROM workspace WHERE workspace_id = ?", String.class, WORKSPACE_ID);
        assertThat(title).isEqualTo("Jinear IT");
    }

    @Test
    void should_refuse_title_update_without_session() {
        WorkspaceTitleUpdateRequest request = titleRequest("Renamed Without Session");

        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TITLE_URL, buildGuestHeaders(), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_workspace_tier_for_admin() {
        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TIER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), null, WORKSPACE_ID, "PRO");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer tier = jdbcTemplate.queryForObject("SELECT tier FROM workspace WHERE workspace_id = ?", Integer.class, WORKSPACE_ID);
        assertThat(tier).isEqualTo(1);
    }

    @Test
    void should_downgrade_workspace_tier_for_admin() {
        put(WORKSPACE_TIER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), null, WORKSPACE_ID, "PRO");

        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TIER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), null, WORKSPACE_ID, "BASIC");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer tier = jdbcTemplate.queryForObject("SELECT tier FROM workspace WHERE workspace_id = ?", Integer.class, WORKSPACE_ID);
        assertThat(tier).isZero();
    }

    @Test
    void should_refuse_tier_update_when_workspace_does_not_exist() {
        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TIER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), null, UNKNOWN_ID, "PRO");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Disabled("JIN-633")
    @Test
    void should_refuse_tier_update_when_tier_is_unknown() {
        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TIER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), null, WORKSPACE_ID, "GOLD");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        Integer tier = jdbcTemplate.queryForObject("SELECT tier FROM workspace WHERE workspace_id = ?", Integer.class, WORKSPACE_ID);
        assertThat(tier).isZero();
    }

    @Test
    void should_refuse_tier_update_for_non_admin() {
        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TIER_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), null, WORKSPACE_ID, "PRO");

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer tier = jdbcTemplate.queryForObject("SELECT tier FROM workspace WHERE workspace_id = ?", Integer.class, WORKSPACE_ID);
        assertThat(tier).isZero();
    }

    @Test
    void should_refuse_tier_update_without_session() {
        EntityExchangeResult<JsonNode> result = put(WORKSPACE_TIER_URL, buildGuestHeaders(), null, WORKSPACE_ID, "PRO");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_delete_workspace_with_its_members_and_projects_for_admin() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String workspacePassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace WHERE workspace_id = ?", String.class, WORKSPACE_ID);
        Integer activeMemberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE workspace_id = ? AND passive_id IS NULL", Integer.class, WORKSPACE_ID);
        Integer activeProjectCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project WHERE workspace_id = ? AND passive_id IS NULL", Integer.class, WORKSPACE_ID);
        Integer activeProjectMemberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_member WHERE workspace_id = ? AND passive_id IS NULL", Integer.class, WORKSPACE_ID);
        assertThat(workspacePassiveId).isNotNull();
        assertThat(activeMemberCount).isZero();
        assertThat(activeProjectCount).isZero();
        assertThat(activeProjectMemberCount).isZero();
        EntityExchangeResult<JsonNode> listResult = get(WORKSPACE_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), 0);
        List<String> workspaceIds = listResult.getResponseBody().path("data").path("content").valueStream()
                .map(workspace -> workspace.path("workspaceId").asString())
                .toList();
        assertThat(workspaceIds).containsExactly(OUTSIDER_WORKSPACE_ID);
    }

    @Test
    void should_refuse_workspace_deletion_when_workspace_does_not_exist() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_workspace_deletion_for_non_admin() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), WORKSPACE_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String workspacePassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace WHERE workspace_id = ?", String.class, WORKSPACE_ID);
        assertThat(workspacePassiveId).isNull();
    }

    @Test
    void should_refuse_workspace_deletion_without_session() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_URL, buildGuestHeaders(), WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_workspace_members_with_their_roles_for_admin() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode page = result.getResponseBody().path("data");
        List<String> accountIds = page.path("content").valueStream()
                .map(member -> member.path("accountId").asString())
                .toList();
        assertThat(accountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(page.path("totalElements").asLong()).isEqualTo(2L);
        assertThat(page.path("size").asInt()).isEqualTo(250);
    }

    @Test
    void should_list_empty_page_of_members_after_the_last_page() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, 1);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("data").path("content").size()).isZero();
    }

    @Test
    void should_refuse_workspace_member_listing_for_non_admin() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_MEMBER_LIST_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), WORKSPACE_ID, 0);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_workspace_member_listing_without_session() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_MEMBER_LIST_URL, buildGuestHeaders(), WORKSPACE_ID, 0);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_add_account_to_workspace_with_the_given_role_for_admin() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(OUTSIDER_ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String role = jdbcTemplate.queryForObject("SELECT role FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL", String.class, WORKSPACE_ID, OUTSIDER_ACCOUNT_ID);
        assertThat(role).isEqualTo("ADMIN");
        EntityExchangeResult<JsonNode> listResult = get(WORKSPACE_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, 0);
        assertThat(listResult.getResponseBody().path("data").path("totalElements").asLong()).isEqualTo(3L);
    }

    @Test
    void should_refuse_adding_an_account_that_is_already_a_workspace_member() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(MEMBER_ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        String role = jdbcTemplate.queryForObject("SELECT role FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL", String.class, WORKSPACE_ID, MEMBER_ACCOUNT_ID);
        assertThat(role).isEqualTo("MEMBER");
    }

    @Test
    void should_refuse_adding_an_account_that_does_not_exist() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(UNKNOWN_ID, WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Disabled("JIN-641")
    @Test
    void should_refuse_adding_an_account_to_a_workspace_that_does_not_exist() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(OUTSIDER_ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_a_member_when_role_is_missing() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(OUTSIDER_ACCOUNT_ID, null);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_adding_a_member_when_account_id_is_blank() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest("", WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_adding_a_member_for_non_admin() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(OUTSIDER_ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer memberCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE workspace_id = ? AND account_id = ?", Integer.class, WORKSPACE_ID, OUTSIDER_ACCOUNT_ID);
        assertThat(memberCount).isZero();
    }

    @Test
    void should_refuse_adding_a_member_without_session() {
        AdminWorkspaceMemberAddRequest request = memberAddRequest(OUTSIDER_ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);

        EntityExchangeResult<JsonNode> result = post(WORKSPACE_MEMBER_URL, buildGuestHeaders(), request, WORKSPACE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_remove_workspace_member_for_admin() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, MEMBER_WORKSPACE_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_member WHERE workspace_member_id = ?", String.class, MEMBER_WORKSPACE_MEMBER_ID);
        assertThat(passiveId).isNotNull();
        EntityExchangeResult<JsonNode> listResult = get(WORKSPACE_MEMBER_LIST_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, 0);
        List<String> accountIds = listResult.getResponseBody().path("data").path("content").valueStream()
                .map(member -> member.path("accountId").asString())
                .toList();
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
    }

    @Test
    void should_remove_an_owner_when_another_owner_exists() {
        AdminWorkspaceMemberAddRequest addRequest = memberAddRequest(OUTSIDER_ACCOUNT_ID, WorkspaceAccountRoleType.OWNER);
        post(WORKSPACE_MEMBER_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), addRequest, WORKSPACE_ID);

        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, OWNER_WORKSPACE_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_member WHERE workspace_member_id = ?", String.class, OWNER_WORKSPACE_MEMBER_ID);
        assertThat(passiveId).isNotNull();
    }

    @Test
    void should_refuse_removing_the_last_owner_of_a_workspace() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, OWNER_WORKSPACE_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(LAST_OWNER_ERROR_CODE);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_member WHERE workspace_member_id = ?", String.class, OWNER_WORKSPACE_MEMBER_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_removing_a_member_of_another_workspace() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), OUTSIDER_WORKSPACE_ID, MEMBER_WORKSPACE_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_member WHERE workspace_member_id = ?", String.class, MEMBER_WORKSPACE_MEMBER_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_removing_a_member_that_does_not_exist() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildAdminHeaders(ADMIN_ACCOUNT_ID), WORKSPACE_ID, UNKNOWN_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_removing_a_member_for_non_admin() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildMemberHeaders(OWNER_ACCOUNT_ID), WORKSPACE_ID, MEMBER_WORKSPACE_MEMBER_ID);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM workspace_member WHERE workspace_member_id = ?", String.class, MEMBER_WORKSPACE_MEMBER_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_removing_a_member_without_session() {
        EntityExchangeResult<JsonNode> result = delete(WORKSPACE_MEMBER_REMOVE_URL, buildGuestHeaders(), WORKSPACE_ID, MEMBER_WORKSPACE_MEMBER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> get(String uri, HttpHeaders requestHeaders, Object... uriVariables) {
        return restTestClient.get()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> post(String uri, HttpHeaders requestHeaders, Object body, Object... uriVariables) {
        return restTestClient.post()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> put(String uri, HttpHeaders requestHeaders, Object body, Object... uriVariables) {
        if (body == null) {
            return restTestClient.put()
                    .uri(uri, uriVariables)
                    .headers(headers -> headers.addAll(requestHeaders))
                    .exchange()
                    .expectBody(JsonNode.class)
                    .returnResult();
        }
        return restTestClient.put()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> delete(String uri, HttpHeaders requestHeaders, Object... uriVariables) {
        return restTestClient.delete()
                .uri(uri, uriVariables)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private AdminWorkspaceInitializeRequest initializeRequest(String title, String handle, String ownerAccountId) {
        AdminWorkspaceInitializeRequest request = new AdminWorkspaceInitializeRequest();
        request.setTitle(title);
        request.setHandle(handle);
        request.setOwnerAccountId(ownerAccountId);
        return request;
    }

    private WorkspaceTitleUpdateRequest titleRequest(String title) {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle(title);
        return request;
    }

    private AdminWorkspaceMemberAddRequest memberAddRequest(String accountId, WorkspaceAccountRoleType role) {
        AdminWorkspaceMemberAddRequest request = new AdminWorkspaceMemberAddRequest();
        request.setAccountId(accountId);
        request.setRole(role);
        return request;
    }
}

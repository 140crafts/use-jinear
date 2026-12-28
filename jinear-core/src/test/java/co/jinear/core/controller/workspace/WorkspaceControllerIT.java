package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import co.jinear.core.model.request.workspace.WorkspaceTitleUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
import co.jinear.core.model.response.workspace.WorkspaceBaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class WorkspaceControllerIT extends BaseIT {

    private static final String WORKSPACE_BASE_URL = "/v1/workspace";
    private static final String PROJECT_LISTING_URL = "/v1/project/from-workspace/{workspaceId}";
    private static final String WORKFLOW_STATUS_LISTING_URL = "/v1/project/workflow-status/{projectId}/list";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String NEW_WORKSPACE_TITLE = "Acme Labs";
    private static final String NEW_WORKSPACE_HANDLE = "acme-labs";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String USERNAME_TAKEN_ERROR_CODE = "19001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String WORKSPACE_TITLE_SQL = "SELECT title FROM workspace WHERE workspace_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_workspace_with_owner_membership_initial_project_statuses_and_notebook() {
        EntityExchangeResult<WorkspaceBaseResponse> result = restTestClient.post()
                .uri(uriBuilder -> uriBuilder.path(WORKSPACE_BASE_URL)
                        .queryParam("title", NEW_WORKSPACE_TITLE)
                        .queryParam("description", "Research workspace")
                        .queryParam("handle", NEW_WORKSPACE_HANDLE)
                        .build())
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceBaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        WorkspaceDto workspaceDto = result.getResponseBody().getWorkspace();
        String newWorkspaceId = workspaceDto.getWorkspaceId();
        assertThat(newWorkspaceId).isNotBlank();
        assertThat(workspaceDto.getTitle()).isEqualTo(NEW_WORKSPACE_TITLE);
        assertThat(workspaceDto.getDescription()).isEqualTo("Research workspace");
        assertThat(workspaceDto.getUsername()).isEqualTo(NEW_WORKSPACE_HANDLE);
        assertThat(workspaceDto.getTier()).isEqualTo(WorkspaceTier.BASIC);
        assertThat(workspaceDto.getSettings().getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        assertThat(workspaceDto.getSettings().getJoinType()).isEqualTo(WorkspaceJoinType.WITH_REQUEST);

        String ownerRole = jdbcTemplate.queryForObject("SELECT role FROM workspace_member WHERE workspace_id = ? AND account_id = ? AND passive_id IS NULL", String.class, newWorkspaceId, OUTSIDER_ACCOUNT_ID);
        assertThat(ownerRole).isEqualTo("OWNER");

        EntityExchangeResult<ProjectListingResponse> projectListingResult = restTestClient.get()
                .uri(PROJECT_LISTING_URL, newWorkspaceId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(ProjectListingResponse.class)
                .returnResult();
        List<ProjectDto> projectDtoList = projectListingResult.getResponseBody().getProjectDtoList();
        assertThat(projectDtoList).hasSize(1);
        ProjectDto initialProjectDto = projectDtoList.getFirst();
        assertThat(initialProjectDto.getName()).isEqualTo(NEW_WORKSPACE_TITLE);
        assertThat(initialProjectDto.getJoinMethod()).isEqualTo(ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);

        EntityExchangeResult<ProjectWorkflowStatusListingResponse> workflowStatusResult = restTestClient.get()
                .uri(WORKFLOW_STATUS_LISTING_URL, initialProjectDto.getProjectId())
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(ProjectWorkflowStatusListingResponse.class)
                .returnResult();
        Map<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>> groupedStatuses = workflowStatusResult.getResponseBody().getGroupedProjectWorkflowStatusListDto().getGroupedProjectWorkflowStatuses();
        assertThat(groupedStatuses).containsOnlyKeys(ProjectWorkflowStateGroup.values());
        assertThat(groupedStatuses.values()).allSatisfy(statuses -> assertThat(statuses).hasSize(1));

        Integer notebookCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM notebook WHERE workspace_id = ? AND owner_id = ? AND title = ?", Integer.class, newWorkspaceId, OUTSIDER_ACCOUNT_ID, NEW_WORKSPACE_HANDLE);
        assertThat(notebookCount).isEqualTo(1);
        String notebookActivitySessionId = jdbcTemplate.queryForObject("SELECT performed_by_session_id FROM workspace_activity WHERE workspace_id = ? AND activity_type = 'NOTEBOOK_INITIALIZED'", String.class, newWorkspaceId);
        assertThat(notebookActivitySessionId).isEqualTo("session-of-" + OUTSIDER_ACCOUNT_ID);

        Map<String, Object> displayPreference = jdbcTemplate.queryForMap("SELECT preferred_workspace_id, preferred_project_id FROM workspace_display_preference WHERE account_id = ? AND passive_id IS NULL", OUTSIDER_ACCOUNT_ID);
        assertThat(displayPreference.get("preferred_workspace_id")).isEqualTo(newWorkspaceId);
        assertThat(displayPreference.get("preferred_project_id")).isEqualTo(initialProjectDto.getProjectId());
    }

    @Test
    void should_refuse_workspace_initialization_when_handle_is_taken() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(uriBuilder -> uriBuilder.path(WORKSPACE_BASE_URL)
                        .queryParam("title", NEW_WORKSPACE_TITLE)
                        .queryParam("handle", WORKSPACE_USERNAME)
                        .build())
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(USERNAME_TAKEN_ERROR_CODE);
        Integer workspaceCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace", Integer.class);
        assertThat(workspaceCount).isEqualTo(2);
    }

    @Test
    void should_refuse_workspace_initialization_when_title_is_blank() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(uriBuilder -> uriBuilder.path(WORKSPACE_BASE_URL)
                        .queryParam("title", " ")
                        .queryParam("handle", NEW_WORKSPACE_HANDLE)
                        .build())
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_workspace_initialization_without_session() {
        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(uriBuilder -> uriBuilder.path(WORKSPACE_BASE_URL)
                        .queryParam("title", NEW_WORKSPACE_TITLE)
                        .build())
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_workspace_by_username() {
        EntityExchangeResult<WorkspaceBaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_BASE_URL + "/{workspaceUsername}", WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceBaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        WorkspaceDto workspaceDto = result.getResponseBody().getWorkspace();
        assertThat(workspaceDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceDto.getTitle()).isEqualTo("Jinear IT");
        assertThat(workspaceDto.getUsername()).isEqualTo(WORKSPACE_USERNAME);
        assertThat(workspaceDto.getTier()).isEqualTo(WorkspaceTier.BASIC);
        assertThat(workspaceDto.getSettings().getJoinType()).isEqualTo(WorkspaceJoinType.NEVER);
    }

    @Test
    void should_refuse_workspace_retrieval_by_username_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_BASE_URL + "/{workspaceUsername}", WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_workspace_username_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_BASE_URL + "/{workspaceUsername}", "no-such-workspace")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_retrieve_workspace_by_id() {
        EntityExchangeResult<WorkspaceBaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_BASE_URL + "/with-id/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceBaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getWorkspace().getUsername()).isEqualTo(WORKSPACE_USERNAME);
    }

    @Test
    void should_refuse_workspace_retrieval_by_id_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_BASE_URL + "/with-id/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_update_workspace_title() {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle("Jinear Renamed");

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.put()
                .uri(WORKSPACE_BASE_URL + "/update/{workspaceId}/title", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<WorkspaceBaseResponse> retrieveResult = restTestClient.get()
                .uri(WORKSPACE_BASE_URL + "/with-id/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceBaseResponse.class)
                .returnResult();

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getWorkspace().getTitle()).isEqualTo("Jinear Renamed");
    }

    @Test
    void should_refuse_workspace_title_update_when_title_is_blank() {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle("");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(WORKSPACE_BASE_URL + "/update/{workspaceId}/title", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        String title = jdbcTemplate.queryForObject("SELECT title FROM workspace WHERE workspace_id = ?", String.class, WORKSPACE_ID);
        assertThat(title).isEqualTo("Jinear IT");
    }

    @Test
    void should_refuse_workspace_title_update_for_member_without_admin_role() {
        EntityExchangeResult<BaseResponse> result = updateWorkspaceTitle(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        String title = jdbcTemplate.queryForObject(WORKSPACE_TITLE_SQL, String.class, WORKSPACE_ID);
        assertThat(title).isEqualTo("Jinear IT");
    }

    @Test
    void should_refuse_workspace_title_update_for_account_outside_workspace() {
        EntityExchangeResult<BaseResponse> result = updateWorkspaceTitle(OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        String title = jdbcTemplate.queryForObject(WORKSPACE_TITLE_SQL, String.class, WORKSPACE_ID);
        assertThat(title).isEqualTo("Jinear IT");
    }

    private EntityExchangeResult<BaseResponse> updateWorkspaceTitle(String accountId) {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle("Jinear Renamed");
        return restTestClient.put()
                .uri(WORKSPACE_BASE_URL + "/update/{workspaceId}/title", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}

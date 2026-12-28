package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceDisplayPreferenceResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_display_preference_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/workspace_display_preference_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class WorkspaceDisplayPreferenceControllerIT extends BaseIT {

    private static final String DISPLAY_PREFERENCE_BASE_URL = "/v1/workspace/display-preferences";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OUTSIDER_WORKSPACE_USERNAME = "outsider-it";
    private static final String OUTSIDER_PROJECT_ID = "it-project-outsider";
    private static final String OUTSIDER_PROJECT_USERNAME = "out";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String PREFERENCE_QUERY = "SELECT preferred_workspace_id, preferred_project_id FROM workspace_display_preference WHERE account_id = ? AND passive_id IS NULL";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_set_preferred_workspace_and_switch_to_first_project_of_that_workspace() {
        EntityExchangeResult<WorkspaceDisplayPreferenceResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/{workspaceId}/set-preferred", OUTSIDER_WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceDisplayPreferenceResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = result.getResponseBody().getWorkspaceDisplayPreferenceDto();
        assertThat(workspaceDisplayPreferenceDto.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(workspaceDisplayPreferenceDto.getPreferredWorkspaceId()).isEqualTo(OUTSIDER_WORKSPACE_ID);
        assertThat(workspaceDisplayPreferenceDto.getPreferredProjectId()).isEqualTo(OUTSIDER_PROJECT_ID);
        assertThat(workspaceDisplayPreferenceDto.getWorkspace().getUsername()).isEqualTo(OUTSIDER_WORKSPACE_USERNAME);
        assertThat(workspaceDisplayPreferenceDto.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        assertThat(workspaceDisplayPreferenceDto.getProjectRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
        Map<String, Object> storedPreference = jdbcTemplate.queryForMap(PREFERENCE_QUERY, MEMBER_ACCOUNT_ID);
        assertThat(storedPreference.get("preferred_workspace_id")).isEqualTo(OUTSIDER_WORKSPACE_ID);
        assertThat(storedPreference.get("preferred_project_id")).isEqualTo(OUTSIDER_PROJECT_ID);
    }

    @Test
    void should_keep_preferred_project_when_preferred_workspace_does_not_change() {
        EntityExchangeResult<WorkspaceDisplayPreferenceResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/{workspaceId}/set-preferred", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceDisplayPreferenceResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = result.getResponseBody().getWorkspaceDisplayPreferenceDto();
        assertThat(workspaceDisplayPreferenceDto.getPreferredWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceDisplayPreferenceDto.getPreferredProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceDisplayPreferenceDto.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.OWNER);
        assertThat(workspaceDisplayPreferenceDto.getProjectRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
    }

    @Test
    void should_set_preferred_workspace_by_workspace_username() {
        EntityExchangeResult<WorkspaceDisplayPreferenceResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/with-username/{workspaceUsername}/set-preferred", OUTSIDER_WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceDisplayPreferenceResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = result.getResponseBody().getWorkspaceDisplayPreferenceDto();
        assertThat(workspaceDisplayPreferenceDto.getPreferredWorkspaceId()).isEqualTo(OUTSIDER_WORKSPACE_ID);
        assertThat(workspaceDisplayPreferenceDto.getPreferredProjectId()).isEqualTo(OUTSIDER_PROJECT_ID);
    }

    @Test
    void should_refuse_preferred_workspace_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/{workspaceId}/set-preferred", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        Map<String, Object> storedPreference = jdbcTemplate.queryForMap(PREFERENCE_QUERY, OUTSIDER_ACCOUNT_ID);
        assertThat(storedPreference.get("preferred_workspace_id")).isEqualTo(OUTSIDER_WORKSPACE_ID);
    }

    @Test
    void should_refuse_preferred_workspace_without_session() {
        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/{workspaceId}/set-preferred", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_set_preferred_project_and_its_workspace() {
        EntityExchangeResult<WorkspaceDisplayPreferenceResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/{workspaceId}/set-preferred-project/{projectId}", OUTSIDER_WORKSPACE_ID, OUTSIDER_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceDisplayPreferenceResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = result.getResponseBody().getWorkspaceDisplayPreferenceDto();
        assertThat(workspaceDisplayPreferenceDto.getPreferredWorkspaceId()).isEqualTo(OUTSIDER_WORKSPACE_ID);
        assertThat(workspaceDisplayPreferenceDto.getPreferredProjectId()).isEqualTo(OUTSIDER_PROJECT_ID);
        assertThat(workspaceDisplayPreferenceDto.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        Map<String, Object> storedPreference = jdbcTemplate.queryForMap(PREFERENCE_QUERY, MEMBER_ACCOUNT_ID);
        assertThat(storedPreference.get("preferred_workspace_id")).isEqualTo(OUTSIDER_WORKSPACE_ID);
        assertThat(storedPreference.get("preferred_project_id")).isEqualTo(OUTSIDER_PROJECT_ID);
    }

    @Test
    void should_set_preferred_project_by_workspace_and_project_usernames() {
        EntityExchangeResult<WorkspaceDisplayPreferenceResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/with-username/{workspaceUsername}/set-preferred-project/{projectUsername}", OUTSIDER_WORKSPACE_USERNAME, OUTSIDER_PROJECT_USERNAME)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceDisplayPreferenceResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getWorkspaceDisplayPreferenceDto().getPreferredProjectId()).isEqualTo(OUTSIDER_PROJECT_ID);
    }

    @Test
    void should_refuse_preferred_project_when_account_has_no_project_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(DISPLAY_PREFERENCE_BASE_URL + "/{workspaceId}/set-preferred-project/{projectId}", WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Map<String, Object> storedPreference = jdbcTemplate.queryForMap(PREFERENCE_QUERY, OUTSIDER_ACCOUNT_ID);
        assertThat(storedPreference.get("preferred_project_id")).isEqualTo(OUTSIDER_PROJECT_ID);
    }
}

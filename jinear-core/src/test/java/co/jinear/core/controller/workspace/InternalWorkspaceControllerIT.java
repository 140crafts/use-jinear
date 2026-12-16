package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import co.jinear.core.model.response.workspace.WorkspaceBaseResponse;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class InternalWorkspaceControllerIT extends BaseIT {

    private static final String INTERNAL_WORKSPACE_BASE_URL = "/v1/internal/workspace";
    private static final String INTERNAL_ACCOUNT_ID = "it-internal-service";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String WORKSPACE_USERNAME = "jinear-it";
    private static final String WORKSPACE_TITLE = "Jinear IT";

    @Autowired
    private JwtHelper jwtHelper;

    @Test
    void should_retrieve_workspace_by_username_for_internal_caller() {
        EntityExchangeResult<WorkspaceBaseResponse> result = restTestClient.get()
                .uri(INTERNAL_WORKSPACE_BASE_URL + "/{workspaceUsername}", WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildInternalHeaders()))
                .exchange()
                .expectBody(WorkspaceBaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        WorkspaceDto workspaceDto = result.getResponseBody().getWorkspace();
        assertThat(workspaceDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceDto.getTitle()).isEqualTo(WORKSPACE_TITLE);
    }

    @Test
    void should_retrieve_workspace_by_id_for_internal_caller() {
        EntityExchangeResult<WorkspaceBaseResponse> result = restTestClient.get()
                .uri(INTERNAL_WORKSPACE_BASE_URL + "/with-id/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildInternalHeaders()))
                .exchange()
                .expectBody(WorkspaceBaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        WorkspaceDto workspaceDto = result.getResponseBody().getWorkspace();
        assertThat(workspaceDto.getUsername()).isEqualTo(WORKSPACE_USERNAME);
        assertThat(workspaceDto.getTitle()).isEqualTo(WORKSPACE_TITLE);
    }

    @Test
    void should_return_not_found_when_internal_caller_asks_for_unknown_workspace() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(INTERNAL_WORKSPACE_BASE_URL + "/with-id/{workspaceId}", "no-such-workspace")
                .headers(headers -> headers.addAll(buildInternalHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_retrieve_workspaces_of_an_account_for_internal_caller() {
        EntityExchangeResult<AccountWorkspacesResponse> result = restTestClient.get()
                .uri(INTERNAL_WORKSPACE_BASE_URL + "/by-account/{accountId}", MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildInternalHeaders()))
                .exchange()
                .expectBody(AccountWorkspacesResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<DetailedWorkspaceMemberDto> workspaces = result.getResponseBody().getWorkspaces();
        assertThat(workspaces).hasSize(1);
        DetailedWorkspaceMemberDto membership = workspaces.getFirst();
        assertThat(membership.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(membership.getRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        assertThat(membership.getWorkspace().getUsername()).isEqualTo(WORKSPACE_USERNAME);
    }

    @Test
    void should_refuse_internal_workspace_endpoint_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(INTERNAL_WORKSPACE_BASE_URL + "/{workspaceUsername}", WORKSPACE_USERNAME)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private HttpHeaders buildInternalHeaders() {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"));
        AuthResponseVo authResponseVo = new AuthResponseVo(INTERNAL_ACCOUNT_ID, LocaleType.EN, authorities);
        String token = jwtHelper.generateToken(authResponseVo, "session-of-" + INTERNAL_ACCOUNT_ID);
        HttpHeaders headers = buildGuestHeaders();
        headers.add(HttpHeaders.COOKIE, JwtHelper.JWT_COOKIE + "=" + token);
        return headers;
    }
}

package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.project.ProjectMemberManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpProjectMemberView;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListProjectMembersToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "ws-1";

    @Mock
    private ProjectMemberManager projectMemberManager;

    private ListProjectMembersTool listProjectMembersTool;

    @BeforeEach
    void setUp() {
        listProjectMembersTool = new ListProjectMembersTool(projectMemberManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listProjectMembersTool.definition();

        assertThat(definition.getName()).isEqualTo("list_project_members");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_list_the_members_of_that_project_only_with_a_project_id() {
        ProjectMemberListingResponse response = responseWithOneMemberOf("project-1");
        when(projectMemberManager.retrieveMembersOfProjectInWorkspace(WORKSPACE_ID, "project-1", 0)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"ws-1","projectId":"project-1"}
                """);

        McpToolResult result = listProjectMembersTool.call(context, arguments);

        assertThat(itemsOf(result))
                .extracting(McpProjectMemberView::getProjectId, McpProjectMemberView::getAccountId, McpProjectMemberView::getUsername, McpProjectMemberView::getRole)
                .containsExactly(tuple("project-1", "account-1", "ali", "MEMBER"));
        verify(projectMemberManager, never()).retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(any(), anyInt());
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_list_the_members_of_every_project_of_the_account_without_a_project_id() {
        ProjectMemberListingResponse response = responseWithOneMemberOf("project-2");
        when(projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(WORKSPACE_ID, 2)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"ws-1","page":2}
                """);

        McpToolResult result = listProjectMembersTool.call(context, arguments);

        assertThat(itemsOf(result)).extracting(McpProjectMemberView::getProjectId).containsExactly("project-2");
        verify(projectMemberManager, never()).retrieveMembersOfProjectInWorkspace(any(), any(), anyInt());
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"projectId":"project-1"}
                """);

        assertThatThrownBy(() -> listProjectMembersTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(projectMemberManager);
    }

    private ProjectMemberListingResponse responseWithOneMemberOf(String projectId) {
        AccountDto account = new AccountDto();
        account.setUsername("ali");
        account.setEmail("ali@example.com");
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setProjectMemberId("membership-1");
        membership.setProjectId(projectId);
        membership.setAccountId("account-1");
        membership.setRole(ProjectMemberRoleType.MEMBER);
        membership.setAccount(account);
        ProjectMemberListingResponse response = new ProjectMemberListingResponse();
        response.setProjectMemberDtoList(new PageDto<>(new PageImpl<>(List.of(membership))));
        return response;
    }

    @SuppressWarnings("unchecked")
    private List<McpProjectMemberView> itemsOf(McpToolResult result) {
        return ((McpPageView<McpProjectMemberView>) result.getStructuredContent()).getItems();
    }
}

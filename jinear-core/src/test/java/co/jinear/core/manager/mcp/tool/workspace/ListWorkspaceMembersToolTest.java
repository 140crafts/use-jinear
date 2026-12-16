package co.jinear.core.manager.mcp.tool.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.workspace.WorkspaceMemberRetrieveManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpMemberView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.response.workspace.WorkspaceMemberListingBaseResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListWorkspaceMembersToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceMemberRetrieveManager workspaceMemberRetrieveManager;

    private ListWorkspaceMembersTool listWorkspaceMembersTool;

    @BeforeEach
    void setUp() {
        listWorkspaceMembersTool = new ListWorkspaceMembersTool(workspaceMemberRetrieveManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listWorkspaceMembersTool.definition();

        assertThat(definition.getName()).isEqualTo("list_workspace_members");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_the_members_of_the_workspace_for_the_page() {
        AccountDto account = new AccountDto();
        account.setUsername("ali");
        account.setEmail("ali@example.com");
        WorkspaceMemberDto member = new WorkspaceMemberDto();
        member.setWorkspaceMemberId("member-1");
        member.setWorkspaceId(WORKSPACE_ID);
        member.setAccountId("account-2");
        member.setRole(WorkspaceAccountRoleType.ADMIN);
        member.setAccount(account);
        WorkspaceMemberListingBaseResponse response = new WorkspaceMemberListingBaseResponse();
        response.setWorkspaceMemberDtoPage(new PageDto<>(new PageImpl<>(List.of(member))));
        when(workspaceMemberRetrieveManager.retrieveWorkspaceMembers(WORKSPACE_ID, 1)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","page":1}
                """);

        McpToolResult result = listWorkspaceMembersTool.call(context, arguments);

        McpMemberView item = ((McpPageView<McpMemberView>) result.getStructuredContent()).getItems().getFirst();
        assertThat(item.getWorkspaceMemberId()).isEqualTo("member-1");
        assertThat(item.getAccountId()).isEqualTo("account-2");
        assertThat(item.getRole()).isEqualTo("ADMIN");
        assertThat(item.getUsername()).isEqualTo("ali");
        assertThat(item.getEmail()).isEqualTo("ali@example.com");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listWorkspaceMembersTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(workspaceMemberRetrieveManager);
    }
}

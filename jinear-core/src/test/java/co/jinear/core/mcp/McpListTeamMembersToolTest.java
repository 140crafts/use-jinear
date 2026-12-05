package co.jinear.core.mcp;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.workspace.ListTeamMembersTool;
import co.jinear.core.manager.team.TeamMemberManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpTeamMemberView;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class McpListTeamMembersToolTest {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builderWithJackson2Defaults().build();

    private final TeamMemberManager teamMemberManager = Mockito.mock(TeamMemberManager.class);
    private final ListTeamMembersTool tool = new ListTeamMembersTool(teamMemberManager, new McpViewConverter());

    private TeamMemberListingResponse responseWithOneMemberOf(String teamId) {
        AccountDto account = new AccountDto();
        account.setUsername("ali");
        account.setEmail("ali@example.com");
        TeamMemberDto membership = new TeamMemberDto();
        membership.setTeamMemberId("membership-1");
        membership.setTeamId(teamId);
        membership.setAccountId("account-1");
        membership.setRole(TeamMemberRoleType.MEMBER);
        membership.setAccount(account);
        TeamMemberListingResponse response = new TeamMemberListingResponse();
        response.setTeamMemberDtoList(new PageDto<>(new PageImpl<>(List.of(membership))));
        return response;
    }

    @SuppressWarnings("unchecked")
    private List<McpTeamMemberView> itemsOf(McpToolResult result) {
        return ((McpPageView<McpTeamMemberView>) result.getStructuredContent()).getItems();
    }

    @Test
    void withATeamIdItListsTheMembersOfThatTeamOnly() throws Exception {
        Mockito.when(teamMemberManager.retrieveMembersOfTeamInWorkspace("ws-1", "team-1", 0)).thenReturn(responseWithOneMemberOf("team-1"));

        McpToolResult result = tool.call(context(), args("{\"workspaceId\":\"ws-1\",\"teamId\":\"team-1\"}"));

        assertThat(itemsOf(result))
                .extracting(McpTeamMemberView::getTeamId, McpTeamMemberView::getAccountId, McpTeamMemberView::getUsername, McpTeamMemberView::getRole)
                .containsExactly(tuple("team-1", "account-1", "ali", "MEMBER"));
        Mockito.verify(teamMemberManager, Mockito.never()).retrieveMembersOfEveryTeamOfCurrentAccountInWorkspace(Mockito.any(), Mockito.anyInt());
    }

    @Test
    void withoutATeamIdItListsTheMembersOfEveryTeamOfTheAccount() throws Exception {
        Mockito.when(teamMemberManager.retrieveMembersOfEveryTeamOfCurrentAccountInWorkspace("ws-1", 2)).thenReturn(responseWithOneMemberOf("team-2"));

        McpToolResult result = tool.call(context(), args("{\"workspaceId\":\"ws-1\",\"page\":2}"));

        assertThat(itemsOf(result)).extracting(McpTeamMemberView::getTeamId).containsExactly("team-2");
        Mockito.verify(teamMemberManager, Mockito.never()).retrieveMembersOfTeamInWorkspace(Mockito.any(), Mockito.any(), Mockito.anyInt());
    }

    @Test
    void theViewHasNoEmailAndNoMembershipId() throws Exception {
        String viewJson = OBJECT_MAPPER.writeValueAsString(new McpViewConverter().teamMember(responseWithOneMemberOf("team-1").getTeamMemberDtoList().getContent().getFirst()));

        assertThat(viewJson).doesNotContain("ali@example.com").doesNotContain("membership-1");
    }

    private McpToolArguments args(String json) throws Exception {
        return McpToolArguments.of(OBJECT_MAPPER.readTree(json), OBJECT_MAPPER, Validation.buildDefaultValidatorFactory().getValidator());
    }

    private McpToolContext context() {
        return McpToolContext.builder().accountId("acc").scopes(Set.of()).build();
    }
}

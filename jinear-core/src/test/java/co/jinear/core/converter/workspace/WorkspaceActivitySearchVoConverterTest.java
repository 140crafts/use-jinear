package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceActivitySearchVoConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";

    private final WorkspaceActivitySearchVoConverter converter = Mappers.getMapper(WorkspaceActivitySearchVoConverter.class);

    @Test
    void should_map_workspace_account_perspective_team_memberships_and_session_to_leave_out() {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        List<TeamMemberDto> teamMembershipsOfAccount = List.of(teamMemberDto);

        WorkspaceActivitySearchVo result = converter.convert(WORKSPACE_ID, ACCOUNT_ID, true, teamMembershipsOfAccount, SESSION_ID);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getAccountIdPerspective()).isEqualTo(ACCOUNT_ID);
        assertThat(result.isAccountWorkspaceAdminOrOwner()).isTrue();
        assertThat(result.getTeamMembershipsOfAccount()).containsExactly(teamMemberDto);
        assertThat(result.getPerformedBySessionIdToLeaveOut()).isEqualTo(SESSION_ID);
        assertThat(result.getCreatedDateAfter()).isNull();
    }

    @Test
    void should_map_account_that_is_not_workspace_admin_or_owner_and_has_no_team() {
        WorkspaceActivitySearchVo result = converter.convert(WORKSPACE_ID, ACCOUNT_ID, false, List.of(), SESSION_ID);

        assertThat(result.isAccountWorkspaceAdminOrOwner()).isFalse();
        assertThat(result.getTeamMembershipsOfAccount()).isEmpty();
    }
}

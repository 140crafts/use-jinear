package co.jinear.core.service.team.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.mockito.Mockito.when;

class TeamMemberSyncServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TeamMemberService teamMemberService;
    @Mock
    private AsyncTeamActivityService asyncTeamActivityService;

    private TeamMemberSyncService teamMemberSyncService;

    @BeforeEach
    void setUp() {
        teamMemberSyncService = new TeamMemberSyncService(teamMemberService, asyncTeamActivityService);
    }

    @Test
    void should_add_workspace_members_except_initializer_and_record_join_activities() {
        List<TeamMemberDto> addedMembers = List.of(new TeamMemberDto(), new TeamMemberDto());
        when(teamMemberService.addAllFromWorkspace(TEAM_ID, List.of(ACCOUNT_ID))).thenReturn(addedMembers);

        teamMemberSyncService.syncTeamMembersWithWorkspace(TEAM_ID, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(teamMemberService, asyncTeamActivityService);
        inOrder.verify(teamMemberService).addAllFromWorkspace(TEAM_ID, List.of(ACCOUNT_ID));
        inOrder.verify(asyncTeamActivityService).initializeTeamMemberAddedBatchActivity(ACCOUNT_ID, addedMembers);
    }
}

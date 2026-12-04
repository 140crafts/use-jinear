package co.jinear.core.team;

import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.team.TeamMemberManager;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.team.member.TeamMemberService;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamMemberManagerMembersOfTeamsTest {

    private static final String CALLER = "caller";

    private final TeamMemberListingService teamMemberListingService = Mockito.mock(TeamMemberListingService.class);
    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TeamAccessValidator teamAccessValidator = Mockito.mock(TeamAccessValidator.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final WorkspaceValidator workspaceValidator = Mockito.mock(WorkspaceValidator.class);
    private final TeamMemberManager teamMemberManager = new TeamMemberManager(
            teamMemberListingService,
            sessionInfoService,
            teamAccessValidator,
            Mockito.mock(TeamRetrieveService.class),
            Mockito.mock(TeamMemberService.class),
            teamMemberRetrieveService,
            Mockito.mock(TeamMemberConverter.class),
            workspaceValidator,
            Mockito.mock(PassiveService.class));

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        Mockito.when(teamMemberListingService.retrieveMembersOfTeamsInTeamAndUsernameOrder(Mockito.any(), Mockito.anyList(), Mockito.anyInt())).thenReturn(Page.empty());
    }

    private TeamMemberDto membershipOfCallerIn(String teamId) {
        TeamMemberDto membership = new TeamMemberDto();
        membership.setAccountId(CALLER);
        membership.setTeamId(teamId);
        return membership;
    }

    @Test
    void oneTeamNeedsTeamAccessInTheWorkspaceAndListsOnlyThatTeam() {
        teamMemberManager.retrieveMembersOfTeamInWorkspace("ws-1", "team-1", 3);

        Mockito.verify(teamAccessValidator).validateTeamAccess(CALLER, "ws-1", "team-1");
        Mockito.verify(teamMemberListingService).retrieveMembersOfTeamsInTeamAndUsernameOrder("ws-1", List.of("team-1"), 3);
    }

    @Test
    void oneTeamWithoutTeamAccessIsRefusedBeforeTheListing() {
        Mockito.doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAccess(CALLER, "ws-1", "team-1");

        assertThatThrownBy(() -> teamMemberManager.retrieveMembersOfTeamInWorkspace("ws-1", "team-1", 0)).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(teamMemberListingService);
    }

    @Test
    void everyTeamListsTheTeamsTheCallerIsAMemberOfInTheWorkspace() {
        Mockito.when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(CALLER, "ws-1")).thenReturn(List.of(membershipOfCallerIn("team-1"), membershipOfCallerIn("team-2")));

        teamMemberManager.retrieveMembersOfEveryTeamOfCurrentAccountInWorkspace("ws-1", 0);

        Mockito.verify(workspaceValidator).validateHasAccess(CALLER, "ws-1");
        Mockito.verify(teamMemberListingService).retrieveMembersOfTeamsInTeamAndUsernameOrder("ws-1", List.of("team-1", "team-2"), 0);
    }
}

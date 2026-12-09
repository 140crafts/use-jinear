package co.jinear.core.service.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.repository.TeamRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.team.member.TeamMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamDeleteServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private TeamMemberService teamMemberService;
    @Mock
    private PassiveService passiveService;

    private TeamDeleteService teamDeleteService;

    @BeforeEach
    void setUp() {
        teamDeleteService = new TeamDeleteService(teamRepository, teamRetrieveService, teamMemberService, passiveService);
    }

    @Test
    void should_passivize_team_and_its_members_with_passive_of_responsible_account() {
        Team team = new Team();
        team.setTeamId(TEAM_ID);
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenReturn(team);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        String passiveId = teamDeleteService.deleteTeam(TEAM_ID, ACCOUNT_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(team.getPassiveId()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(teamRepository, teamMemberService);
        inOrder.verify(teamRepository).save(team);
        inOrder.verify(teamMemberService).removeAllTeamMembersOfATeam(TEAM_ID, PASSIVE_ID);
    }

    @Test
    void should_throw_exception_when_deleting_unknown_team() {
        when(teamRetrieveService.retrieveEntity(TEAM_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> teamDeleteService.deleteTeam(TEAM_ID, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService, teamRepository, teamMemberService);
    }

    @Test
    void should_passivize_all_workspace_teams_and_memberships_with_given_passive() {
        Team firstTeam = new Team();
        Team secondTeam = new Team();
        List<Team> teams = List.of(firstTeam, secondTeam);
        when(teamRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(teams);

        teamDeleteService.deleteAllWorkspaceTeams(WORKSPACE_ID, PASSIVE_ID);

        assertThat(firstTeam.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(secondTeam.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(teamRepository).saveAll(teams);
        verify(teamMemberService).removeAllTeamMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);
        verifyNoInteractions(passiveService);
    }
}

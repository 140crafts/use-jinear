package co.jinear.core.service.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.repository.TeamRepository;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TEAM_USERNAME = "core";
    private static final String TEAM_NAME = "Core";
    private static final String TEAM_TAG = "COR";
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private TeamRepository teamRepository;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TeamDtoConverter teamDtoConverter;

    private TeamRetrieveService teamRetrieveService;

    @BeforeEach
    void setUp() {
        teamRetrieveService = new TeamRetrieveService(teamRepository, workspaceMemberRetrieveService, teamMemberRetrieveService, teamDtoConverter);
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceAccountRoleType.class, names = {"OWNER", "ADMIN"})
    void should_list_all_workspace_teams_for_owner_and_admin(WorkspaceAccountRoleType role) {
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(role);
        when(teamRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(List.of(team));
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        List<TeamDto> result = teamRetrieveService.listWorkspaceTeamsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamDto);
        verifyNoInteractions(teamMemberRetrieveService);
    }

    @Test
    void should_list_only_teams_of_membership_for_member() {
        TeamDto teamDto = new TeamDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeam(teamDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.MEMBER);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(teamMemberDto));

        List<TeamDto> result = teamRetrieveService.listWorkspaceTeamsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamDto);
        verifyNoInteractions(teamRepository);
    }

    @Test
    void should_throw_exception_when_listing_teams_for_guest() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.GUEST);

        assertThatThrownBy(() -> teamRetrieveService.listWorkspaceTeamsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamRepository, teamMemberRetrieveService);
    }

    @Test
    void should_retrieve_team_entity() {
        Team team = new Team();
        when(teamRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.of(team));

        Team result = teamRetrieveService.retrieveEntity(TEAM_ID);

        assertThat(result).isSameAs(team);
    }

    @Test
    void should_throw_exception_when_team_entity_is_not_found() {
        when(teamRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamRetrieveService.retrieveEntity(TEAM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team() {
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        when(teamRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.of(team));
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        TeamDto result = teamRetrieveService.retrieveTeam(TEAM_ID);

        assertThat(result).isSameAs(teamDto);
    }

    @Test
    void should_throw_exception_when_team_is_not_found() {
        when(teamRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamRetrieveService.retrieveTeam(TEAM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_team_by_username() {
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        when(teamRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.of(team));
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        TeamDto result = teamRetrieveService.retrieveActiveTeamByUsername(TEAM_USERNAME, WORKSPACE_ID);

        assertThat(result).isSameAs(teamDto);
    }

    @Test
    void should_throw_exception_when_username_has_no_active_team() {
        when(teamRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamRetrieveService.retrieveActiveTeamByUsername(TEAM_USERNAME, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team_by_username_as_optional() {
        when(teamRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        Optional<TeamDto> result = teamRetrieveService.retrieveTeamByUsernameOptional(TEAM_USERNAME, WORKSPACE_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_team_by_name_including_passives() {
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        when(teamRepository.findByNameAndWorkspaceId(TEAM_NAME, WORKSPACE_ID)).thenReturn(Optional.of(team));
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        Optional<TeamDto> result = teamRetrieveService.retrieveTeamIncludingPassivesByNameOptional(TEAM_NAME, WORKSPACE_ID);

        assertThat(result).containsSame(teamDto);
    }

    @Test
    void should_retrieve_team_by_tag() {
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        when(teamRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(TEAM_TAG, WORKSPACE_ID)).thenReturn(Optional.of(team));
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        TeamDto result = teamRetrieveService.retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID);

        assertThat(result).isSameAs(teamDto);
    }

    @Test
    void should_throw_exception_when_tag_has_no_team() {
        when(teamRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(TEAM_TAG, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamRetrieveService.retrieveTeamByTag(TEAM_TAG, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_check_team_existence_with_state() {
        when(teamRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, TeamStateType.ARCHIVED)).thenReturn(true);

        boolean exists = teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ARCHIVED);

        assertThat(exists).isTrue();
    }

    @Test
    void should_confirm_all_teams_are_active_in_workspace_when_counts_match() {
        when(teamRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, TEAM_IDS, TeamStateType.ACTIVE)).thenReturn(2L);

        boolean allActive = teamRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS);

        assertThat(allActive).isTrue();
    }

    @Test
    void should_refuse_when_any_team_is_not_active_in_workspace() {
        when(teamRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, TEAM_IDS, TeamStateType.ACTIVE)).thenReturn(1L);

        boolean allActive = teamRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS);

        assertThat(allActive).isFalse();
    }

    @Test
    void should_put_active_team_count_in_size_bucket() {
        when(teamRepository.countAllByPassiveIdIsNull()).thenReturn(6L);

        SizeBucket sizeBucket = teamRetrieveService.approximateActiveTeams();

        assertThat(sizeBucket).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
    }
}

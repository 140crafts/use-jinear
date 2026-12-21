package co.jinear.core.service.team.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.repository.TeamMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamMemberRetrieveServiceTest extends BaseTest {

    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final List<String> ACCOUNT_IDS = List.of("account-1", "account-2");
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TeamMemberConverter teamMemberConverter;

    private TeamMemberRetrieveService teamMemberRetrieveService;

    @BeforeEach
    void setUp() {
        teamMemberRetrieveService = new TeamMemberRetrieveService(teamMemberRepository, teamMemberConverter);
    }

    @Test
    void should_retrieve_team_member_entity() {
        TeamMember teamMember = new TeamMember();
        when(teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.of(teamMember));

        TeamMember result = teamMemberRetrieveService.retrieveEntity(TEAM_MEMBER_ID);

        assertThat(result).isSameAs(teamMember);
    }

    @Test
    void should_throw_exception_when_team_member_entity_is_not_found() {
        when(teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamMemberRetrieveService.retrieveEntity(TEAM_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team_member_by_id() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        TeamMemberDto result = teamMemberRetrieveService.retrieve(TEAM_MEMBER_ID);

        assertThat(result).isSameAs(teamMemberDto);
    }

    @Test
    void should_throw_exception_when_team_member_id_is_not_found() {
        when(teamMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamMemberRetrieveService.retrieve(TEAM_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team_member_by_account_and_team() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(Optional.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        TeamMemberDto result = teamMemberRetrieveService.retrieve(ACCOUNT_ID, TEAM_ID);

        assertThat(result).isSameAs(teamMemberDto);
    }

    @Test
    void should_throw_exception_when_account_is_not_in_team() {
        when(teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamMemberRetrieveService.retrieve(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_account_is_not_in_team() {
        when(teamMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(Optional.empty());

        Optional<TeamMemberDto> result = teamMemberRetrieveService.retrieveOptional(ACCOUNT_ID, TEAM_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(teamMemberConverter);
    }

    @Test
    void should_list_all_memberships_of_account_in_active_teams() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID)).thenReturn(List.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(ACCOUNT_ID);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_list_memberships_of_account_in_workspace() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_list_team_ids_of_account_in_workspace_without_conversion() {
        TeamMember firstMembership = new TeamMember();
        firstMembership.setTeamId("team-1");
        TeamMember secondMembership = new TeamMember();
        secondMembership.setTeamId("team-2");
        when(teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(firstMembership, secondMembership));

        List<String> result = teamMemberRetrieveService.retrieveAllTeamIdsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly("team-1", "team-2");
        verifyNoInteractions(teamMemberConverter);
    }

    @Test
    void should_list_memberships_of_account_in_active_teams_of_workspace() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID, TeamStateType.ACTIVE)).thenReturn(List.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_list_team_ids_of_account_in_active_teams_of_workspace_without_conversion() {
        TeamMember firstMembership = new TeamMember();
        firstMembership.setTeamId("team-1");
        TeamMember secondMembership = new TeamMember();
        secondMembership.setTeamId("team-2");
        when(teamMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID, TeamStateType.ACTIVE)).thenReturn(List.of(firstMembership, secondMembership));

        List<String> result = teamMemberRetrieveService.retrieveAllTeamIdsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly("team-1", "team-2");
        verifyNoInteractions(teamMemberConverter);
    }

    @Test
    void should_report_team_member_when_membership_count_is_positive() {
        when(teamMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(1L);

        boolean member = teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID);

        assertThat(member).isTrue();
    }

    @Test
    void should_report_not_team_member_when_membership_count_is_zero() {
        when(teamMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(0L);

        boolean member = teamMemberRetrieveService.isAccountTeamMember(ACCOUNT_ID, TEAM_ID);

        assertThat(member).isFalse();
    }

    @Test
    void should_confirm_all_accounts_are_team_members_when_counts_match() {
        when(teamMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(ACCOUNT_IDS, TEAM_ID)).thenReturn(2L);

        boolean allMembers = teamMemberRetrieveService.isAllTeamMember(ACCOUNT_IDS, TEAM_ID);

        assertThat(allMembers).isTrue();
    }

    @Test
    void should_refuse_when_any_account_is_not_team_member() {
        when(teamMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(ACCOUNT_IDS, TEAM_ID)).thenReturn(1L);

        boolean allMembers = teamMemberRetrieveService.isAllTeamMember(ACCOUNT_IDS, TEAM_ID);

        assertThat(allMembers).isFalse();
    }

    @Test
    void should_report_role_in_team_when_role_count_is_positive() {
        when(teamMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(1L);

        boolean hasRole = teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN);

        assertThat(hasRole).isTrue();
    }

    @Test
    void should_report_no_role_in_team_when_role_count_is_zero() {
        when(teamMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN)).thenReturn(0L);

        boolean hasRole = teamMemberRetrieveService.isAccountHasRoleInTeam(ACCOUNT_ID, TEAM_ID, TeamMemberRoleType.ADMIN);

        assertThat(hasRole).isFalse();
    }

    @Test
    void should_list_memberships_of_account_in_given_teams() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(WORKSPACE_ID, ACCOUNT_ID, TEAM_IDS)).thenReturn(List.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = teamMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, TEAM_IDS);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_retrieve_membership_in_team_of_workspace() {
        TeamMember teamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberRepository.findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID)).thenReturn(Optional.of(teamMember));
        when(teamMemberConverter.map(teamMember)).thenReturn(teamMemberDto);

        Optional<TeamMemberDto> result = teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID);

        assertThat(result).containsSame(teamMemberDto);
    }
}

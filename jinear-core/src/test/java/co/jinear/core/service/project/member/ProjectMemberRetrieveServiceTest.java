package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.repository.ProjectMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMemberRetrieveServiceTest extends BaseTest {

    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final List<String> ACCOUNT_IDS = List.of("account-1", "account-2");
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private ProjectMemberConverter projectMemberConverter;

    private ProjectMemberRetrieveService projectMemberRetrieveService;

    @BeforeEach
    void setUp() {
        projectMemberRetrieveService = new ProjectMemberRetrieveService(projectMemberRepository, projectMemberConverter);
    }

    @Test
    void should_retrieve_team_member_entity() {
        ProjectMember projectMember = new ProjectMember();
        when(projectMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.of(projectMember));

        ProjectMember result = projectMemberRetrieveService.retrieveEntity(TEAM_MEMBER_ID);

        assertThat(result).isSameAs(projectMember);
    }

    @Test
    void should_throw_exception_when_team_member_entity_is_not_found() {
        when(projectMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberRetrieveService.retrieveEntity(TEAM_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team_member_by_id() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        TeamMemberDto result = projectMemberRetrieveService.retrieve(TEAM_MEMBER_ID);

        assertThat(result).isSameAs(teamMemberDto);
    }

    @Test
    void should_throw_exception_when_team_member_id_is_not_found() {
        when(projectMemberRepository.findByTeamMemberIdAndPassiveIdIsNull(TEAM_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberRetrieveService.retrieve(TEAM_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team_member_by_account_and_team() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(Optional.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        TeamMemberDto result = projectMemberRetrieveService.retrieve(ACCOUNT_ID, TEAM_ID);

        assertThat(result).isSameAs(teamMemberDto);
    }

    @Test
    void should_throw_exception_when_account_is_not_in_team() {
        when(projectMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberRetrieveService.retrieve(ACCOUNT_ID, TEAM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_account_is_not_in_team() {
        when(projectMemberRepository.findByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(Optional.empty());

        Optional<TeamMemberDto> result = projectMemberRetrieveService.retrieveOptional(ACCOUNT_ID, TEAM_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(projectMemberConverter);
    }

    @Test
    void should_list_all_memberships_of_account_in_active_teams() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_list_memberships_of_account_in_workspace() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_list_team_ids_of_account_in_workspace_without_conversion() {
        ProjectMember firstMembership = new ProjectMember();
        firstMembership.setTeamId("team-1");
        ProjectMember secondMembership = new ProjectMember();
        secondMembership.setTeamId("team-2");
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(firstMembership, secondMembership));

        List<String> result = projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly("team-1", "team-2");
        verifyNoInteractions(projectMemberConverter);
    }

    @Test
    void should_list_memberships_of_account_in_active_teams_of_workspace() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID, ProjectStateType.ACTIVE)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_list_team_ids_of_account_in_active_teams_of_workspace_without_conversion() {
        ProjectMember firstMembership = new ProjectMember();
        firstMembership.setTeamId("team-1");
        ProjectMember secondMembership = new ProjectMember();
        secondMembership.setTeamId("team-2");
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndTeam_PassiveIdIsNullAndTeam_TeamStateOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID, ProjectStateType.ACTIVE)).thenReturn(List.of(firstMembership, secondMembership));

        List<String> result = projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly("team-1", "team-2");
        verifyNoInteractions(projectMemberConverter);
    }

    @Test
    void should_report_team_member_when_membership_count_is_positive() {
        when(projectMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(1L);

        boolean member = projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID);

        assertThat(member).isTrue();
    }

    @Test
    void should_report_not_team_member_when_membership_count_is_zero() {
        when(projectMemberRepository.countAllByAccountIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID)).thenReturn(0L);

        boolean member = projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, TEAM_ID);

        assertThat(member).isFalse();
    }

    @Test
    void should_confirm_all_accounts_are_team_members_when_counts_match() {
        when(projectMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(ACCOUNT_IDS, TEAM_ID)).thenReturn(2L);

        boolean allMembers = projectMemberRetrieveService.isAllProjectMember(ACCOUNT_IDS, TEAM_ID);

        assertThat(allMembers).isTrue();
    }

    @Test
    void should_refuse_when_any_account_is_not_team_member() {
        when(projectMemberRepository.countAllByAccountIdIsInAndTeamIdAndPassiveIdIsNull(ACCOUNT_IDS, TEAM_ID)).thenReturn(1L);

        boolean allMembers = projectMemberRetrieveService.isAllProjectMember(ACCOUNT_IDS, TEAM_ID);

        assertThat(allMembers).isFalse();
    }

    @Test
    void should_report_role_in_team_when_role_count_is_positive() {
        when(projectMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(1L);

        boolean hasRole = projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN);

        assertThat(hasRole).isTrue();
    }

    @Test
    void should_report_no_role_in_team_when_role_count_is_zero() {
        when(projectMemberRepository.countAllByAccountIdAndTeamIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN)).thenReturn(0L);

        boolean hasRole = projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, TEAM_ID, ProjectMemberRoleType.ADMIN);

        assertThat(hasRole).isFalse();
    }

    @Test
    void should_list_memberships_of_account_in_given_teams() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findAllByWorkspaceIdAndAccountIdAndTeamIdInAndPassiveIdIsNull(WORKSPACE_ID, ACCOUNT_ID, TEAM_IDS)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        List<TeamMemberDto> result = projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, TEAM_IDS);

        assertThat(result).containsExactly(teamMemberDto);
    }

    @Test
    void should_retrieve_membership_in_team_of_workspace() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberRepository.findByAccountIdAndWorkspaceIdAndTeamIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, TEAM_ID)).thenReturn(Optional.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        Optional<TeamMemberDto> result = projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, ACCOUNT_ID);

        assertThat(result).containsSame(teamMemberDto);
    }
}

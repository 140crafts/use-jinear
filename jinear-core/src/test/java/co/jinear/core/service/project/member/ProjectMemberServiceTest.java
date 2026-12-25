package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMemberServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String THIRD_ACCOUNT_ID = "account-3";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private ProjectMemberConverter projectMemberConverter;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private PassiveService passiveService;

    private ProjectMemberService projectMemberService;

    @BeforeEach
    void setUp() {
        projectMemberService = new ProjectMemberService(
                projectMemberRepository,
                projectRetrieveService,
                workspaceMemberListingService,
                projectMemberConverter,
                projectMemberRetrieveService,
                passiveService
        );
    }

    @Test
    void should_save_team_member_with_workspace_of_team() {
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        projectMemberAddVo.setAccountId(ACCOUNT_ID);
        projectMemberAddVo.setTeamId(TEAM_ID);
        projectMemberAddVo.setRole(ProjectMemberRoleType.MEMBER);
        ProjectMember projectMember = new ProjectMember();
        ProjectMember savedProjectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(projectMemberConverter.map(projectMemberAddVo)).thenReturn(projectMember);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(buildTeam());
        when(projectMemberRepository.saveAndFlush(projectMember)).thenReturn(savedProjectMember);
        when(projectMemberConverter.map(savedProjectMember)).thenReturn(teamMemberDto);

        TeamMemberDto result = projectMemberService.addProjectMember(projectMemberAddVo);

        assertThat(result).isSameAs(teamMemberDto);
        assertThat(projectMember.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_not_save_team_member_when_team_is_not_found() {
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        projectMemberAddVo.setTeamId(TEAM_ID);
        ProjectMember projectMember = new ProjectMember();
        when(projectMemberConverter.map(projectMemberAddVo)).thenReturn(projectMember);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectMemberAddVo))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberRepository);
    }

    @Test
    void should_passivize_team_member_with_new_passive() {
        ProjectMember projectMember = new ProjectMember();
        when(projectMemberRetrieveService.retrieveEntity(TEAM_MEMBER_ID)).thenReturn(projectMember);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String passiveId = projectMemberService.removeProjectMember(TEAM_MEMBER_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(projectMember.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(projectMemberRepository).save(projectMember);
    }

    @Test
    void should_add_all_workspace_members_except_excluded_accounts() {
        TeamMemberDto firstSavedDto = new TeamMemberDto();
        TeamMemberDto secondSavedDto = new TeamMemberDto();
        ProjectMember firstSaved = new ProjectMember();
        ProjectMember secondSaved = new ProjectMember();
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(buildTeam());
        when(workspaceMemberListingService.listAllWorkspaceMembers(WORKSPACE_ID)).thenReturn(List.of(
                buildWorkspaceMember(ACCOUNT_ID),
                buildWorkspaceMember(OTHER_ACCOUNT_ID),
                buildWorkspaceMember(THIRD_ACCOUNT_ID)));
        when(projectMemberRepository.saveAll(anyList())).thenReturn(List.of(firstSaved, secondSaved));
        when(projectMemberConverter.map(firstSaved)).thenReturn(firstSavedDto);
        when(projectMemberConverter.map(secondSaved)).thenReturn(secondSavedDto);

        List<TeamMemberDto> result = projectMemberService.addAllFromWorkspace(TEAM_ID, List.of(ACCOUNT_ID));

        assertThat(result).containsExactly(firstSavedDto, secondSavedDto);
        ArgumentCaptor<List<ProjectMember>> membersCaptor = ArgumentCaptor.captor();
        verify(projectMemberRepository).saveAll(membersCaptor.capture());
        List<ProjectMember> newMembers = membersCaptor.getValue();
        assertThat(newMembers).extracting(ProjectMember::getAccountId).containsExactly(OTHER_ACCOUNT_ID, THIRD_ACCOUNT_ID);
        assertThat(newMembers).extracting(ProjectMember::getTeamId).containsOnly(TEAM_ID);
        assertThat(newMembers).extracting(ProjectMember::getWorkspaceId).containsOnly(WORKSPACE_ID);
    }

    @Test
    void should_passivize_all_team_memberships_of_account() {
        ProjectMember firstMembership = new ProjectMember();
        ProjectMember secondMembership = new ProjectMember();
        List<ProjectMember> memberships = List.of(firstMembership, secondMembership);
        when(projectMemberRepository.findAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(memberships);

        projectMemberService.removeAllProjectMembershipsOfAnAccount(ACCOUNT_ID, PASSIVE_ID);

        assertThat(memberships).extracting(ProjectMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(projectMemberRepository).saveAll(memberships);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_passivize_all_members_of_team() {
        ProjectMember firstMembership = new ProjectMember();
        ProjectMember secondMembership = new ProjectMember();
        List<ProjectMember> memberships = List.of(firstMembership, secondMembership);
        when(projectMemberRepository.findAllByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(memberships);

        projectMemberService.removeAllProjectMembersOfAProject(TEAM_ID, PASSIVE_ID);

        assertThat(memberships).extracting(ProjectMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(projectMemberRepository).saveAll(memberships);
    }

    @Test
    void should_passivize_all_team_memberships_of_workspace() {
        ProjectMember firstMembership = new ProjectMember();
        ProjectMember secondMembership = new ProjectMember();
        List<ProjectMember> memberships = List.of(firstMembership, secondMembership);
        when(projectMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(memberships);

        projectMemberService.removeAllProjectMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);

        assertThat(memberships).extracting(ProjectMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(projectMemberRepository).saveAll(memberships);
    }

    private TeamDto buildTeam() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        return teamDto;
    }

    private WorkspaceMemberDto buildWorkspaceMember(String accountId) {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setAccountId(accountId);
        workspaceMemberDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceMemberDto;
    }
}

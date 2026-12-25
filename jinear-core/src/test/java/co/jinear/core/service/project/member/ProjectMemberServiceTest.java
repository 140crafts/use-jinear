package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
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

    private static final String PROJECT_ID = "project-1";
    private static final String PROJECT_MEMBER_ID = "project-member-1";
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
    void should_place_starred_project_after_other_starred_projects() {
        ProjectMember starred = buildMembership("starred", true);
        ProjectMember first = buildMembership("first", false);
        ProjectMember second = buildMembership("second", false);
        when(projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(starred, first, second));

        projectMemberService.changeStarOfProjectMembership(ACCOUNT_ID, WORKSPACE_ID, "second", true);

        assertThat(second.getIsStarred()).isTrue();
        assertThat(List.of(starred.getOrder(), second.getOrder(), first.getOrder())).containsExactly(0, 1, 2);
        verify(projectMemberRepository).saveAll(List.of(starred, second, first));
    }

    @Test
    void should_place_unstarred_project_before_other_unstarred_projects() {
        ProjectMember firstStarred = buildMembership("first-starred", true);
        ProjectMember secondStarred = buildMembership("second-starred", true);
        ProjectMember unstarred = buildMembership("unstarred", false);
        when(projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(firstStarred, secondStarred, unstarred));

        projectMemberService.changeStarOfProjectMembership(ACCOUNT_ID, WORKSPACE_ID, "first-starred", false);

        assertThat(firstStarred.getIsStarred()).isFalse();
        verify(projectMemberRepository).saveAll(List.of(secondStarred, firstStarred, unstarred));
    }

    @Test
    void should_not_save_anything_when_star_is_already_in_wanted_state() {
        ProjectMember starred = buildMembership(PROJECT_ID, true);
        when(projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(starred));

        projectMemberService.changeStarOfProjectMembership(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID, true);

        verifyNoInteractions(projectMemberRepository);
    }

    @Test
    void should_throw_exception_when_starring_project_that_is_not_in_memberships() {
        when(projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> projectMemberService.changeStarOfProjectMembership(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID, true))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberRepository);
    }

    @Test
    void should_store_given_order_and_clear_order_of_projects_that_are_not_listed() {
        ProjectMember first = buildMembership("first", false);
        ProjectMember second = buildMembership("second", false);
        ProjectMember joinedMeanwhile = buildMembership("joined-meanwhile", false);
        joinedMeanwhile.setOrder(1);
        List<ProjectMember> memberships = List.of(first, second, joinedMeanwhile);
        when(projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        projectMemberService.reorderProjectMemberships(ACCOUNT_ID, WORKSPACE_ID, List.of("second", "not-a-member", "first"));

        assertThat(second.getOrder()).isZero();
        assertThat(first.getOrder()).isEqualTo(2);
        assertThat(joinedMeanwhile.getOrder()).isNull();
        verify(projectMemberRepository).saveAll(memberships);
    }

    private ProjectMember buildMembership(String projectId, boolean isStarred) {
        ProjectMember projectMember = new ProjectMember();
        projectMember.setProjectId(projectId);
        projectMember.setIsStarred(isStarred);
        return projectMember;
    }

    @Test
    void should_save_project_member_with_workspace_of_project() {
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        projectMemberAddVo.setAccountId(ACCOUNT_ID);
        projectMemberAddVo.setProjectId(PROJECT_ID);
        projectMemberAddVo.setRole(ProjectMemberRoleType.MEMBER);
        ProjectMember projectMember = new ProjectMember();
        ProjectMember savedProjectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberConverter.map(projectMemberAddVo)).thenReturn(projectMember);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(buildProject());
        when(projectMemberRepository.saveAndFlush(projectMember)).thenReturn(savedProjectMember);
        when(projectMemberConverter.map(savedProjectMember)).thenReturn(projectMemberDto);

        ProjectMemberDto result = projectMemberService.addProjectMember(projectMemberAddVo);

        assertThat(result).isSameAs(projectMemberDto);
        assertThat(projectMember.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_not_save_project_member_when_project_is_not_found() {
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        projectMemberAddVo.setProjectId(PROJECT_ID);
        ProjectMember projectMember = new ProjectMember();
        when(projectMemberConverter.map(projectMemberAddVo)).thenReturn(projectMember);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectMemberAddVo))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberRepository);
    }

    @Test
    void should_passivize_project_member_with_new_passive() {
        ProjectMember projectMember = new ProjectMember();
        when(projectMemberRetrieveService.retrieveEntity(PROJECT_MEMBER_ID)).thenReturn(projectMember);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String passiveId = projectMemberService.removeProjectMember(PROJECT_MEMBER_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(projectMember.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(projectMemberRepository).save(projectMember);
    }

    @Test
    void should_add_all_workspace_members_except_excluded_accounts() {
        ProjectMemberDto firstSavedDto = new ProjectMemberDto();
        ProjectMemberDto secondSavedDto = new ProjectMemberDto();
        ProjectMember firstSaved = new ProjectMember();
        ProjectMember secondSaved = new ProjectMember();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(buildProject());
        when(workspaceMemberListingService.listAllWorkspaceMembers(WORKSPACE_ID)).thenReturn(List.of(
                buildWorkspaceMember(ACCOUNT_ID),
                buildWorkspaceMember(OTHER_ACCOUNT_ID),
                buildWorkspaceMember(THIRD_ACCOUNT_ID)));
        when(projectMemberRepository.saveAll(anyList())).thenReturn(List.of(firstSaved, secondSaved));
        when(projectMemberConverter.map(firstSaved)).thenReturn(firstSavedDto);
        when(projectMemberConverter.map(secondSaved)).thenReturn(secondSavedDto);

        List<ProjectMemberDto> result = projectMemberService.addAllFromWorkspace(PROJECT_ID, List.of(ACCOUNT_ID));

        assertThat(result).containsExactly(firstSavedDto, secondSavedDto);
        ArgumentCaptor<List<ProjectMember>> membersCaptor = ArgumentCaptor.captor();
        verify(projectMemberRepository).saveAll(membersCaptor.capture());
        List<ProjectMember> newMembers = membersCaptor.getValue();
        assertThat(newMembers).extracting(ProjectMember::getAccountId).containsExactly(OTHER_ACCOUNT_ID, THIRD_ACCOUNT_ID);
        assertThat(newMembers).extracting(ProjectMember::getProjectId).containsOnly(PROJECT_ID);
        assertThat(newMembers).extracting(ProjectMember::getWorkspaceId).containsOnly(WORKSPACE_ID);
    }

    @Test
    void should_passivize_all_project_memberships_of_account() {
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
    void should_passivize_all_members_of_project() {
        ProjectMember firstMembership = new ProjectMember();
        ProjectMember secondMembership = new ProjectMember();
        List<ProjectMember> memberships = List.of(firstMembership, secondMembership);
        when(projectMemberRepository.findAllByProjectIdAndPassiveIdIsNull(PROJECT_ID)).thenReturn(memberships);

        projectMemberService.removeAllProjectMembersOfAProject(PROJECT_ID, PASSIVE_ID);

        assertThat(memberships).extracting(ProjectMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(projectMemberRepository).saveAll(memberships);
    }

    @Test
    void should_passivize_all_project_memberships_of_workspace() {
        ProjectMember firstMembership = new ProjectMember();
        ProjectMember secondMembership = new ProjectMember();
        List<ProjectMember> memberships = List.of(firstMembership, secondMembership);
        when(projectMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(memberships);

        projectMemberService.removeAllProjectMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);

        assertThat(memberships).extracting(ProjectMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(projectMemberRepository).saveAll(memberships);
    }

    private ProjectDto buildProject() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        return projectDto;
    }

    private WorkspaceMemberDto buildWorkspaceMember(String accountId) {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setAccountId(accountId);
        workspaceMemberDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceMemberDto;
    }
}

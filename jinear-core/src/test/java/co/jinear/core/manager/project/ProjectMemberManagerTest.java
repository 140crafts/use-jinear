package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.project.AddProjectMemberRequest;
import co.jinear.core.model.request.project.ProjectMembershipReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.CurrentAccountProjectMembershipsResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.ProjectMediaService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberActivityService;
import co.jinear.core.service.project.member.ProjectMemberListingService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMemberManagerTest extends BaseTest {

    private static final String CALLER = "caller";
    private static final String SESSION_ID = "session-1";
    private static final String NEW_MEMBER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String PROJECT_ID = "project-1";
    private static final String SECOND_PROJECT_ID = "project-2";
    private static final String PROJECT_MEMBER_ID = "project-member-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final List<WorkspaceAccountRoleType> WORKSPACE_ADMIN_ROLES = List.of(WorkspaceAccountRoleType.ADMIN, WorkspaceAccountRoleType.OWNER);

    @Mock
    private ProjectMemberListingService projectMemberListingService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private ProjectMemberConverter projectMemberConverter;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private PassiveService passiveService;
    @Mock
    private ProjectMemberActivityService projectMemberActivityService;
    @Mock
    private ProjectMediaService projectMediaService;

    private ProjectMemberManager projectMemberManager;

    @BeforeEach
    void setUp() {
        projectMemberManager = new ProjectMemberManager(
                projectMemberListingService,
                sessionInfoService,
                projectAccessValidator,
                projectRetrieveService,
                projectMemberService,
                projectMemberRetrieveService,
                projectMemberConverter,
                workspaceValidator,
                passiveService,
                projectMemberActivityService,
                projectMediaService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
    }

    @Test
    void should_add_project_member_to_active_project_after_admin_check_and_initialize_activity() {
        AddProjectMemberRequest request = buildAddRequest();
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(true);
        when(projectMemberConverter.map(request)).thenReturn(projectMemberAddVo);
        when(projectMemberService.addProjectMember(projectMemberAddVo)).thenReturn(projectMemberDto);

        BaseResponse response = projectMemberManager.addProjectMember(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectRetrieveService, projectMemberService, projectMemberActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, PROJECT_ID);
        inOrder.verify(projectRetrieveService).checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE);
        inOrder.verify(projectMemberService).addProjectMember(projectMemberAddVo);
        inOrder.verify(projectMemberActivityService).initializeProjectMemberAddedActivity(CALLER, SESSION_ID, projectMemberDto);
    }

    @Test
    void should_throw_exception_when_adding_member_to_project_that_is_not_active() {
        AddProjectMemberRequest request = buildAddRequest();
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> projectMemberManager.addProjectMember(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberConverter, projectMemberService);
    }

    @Test
    void should_throw_exception_when_adding_member_without_project_or_workspace_admin_access() {
        AddProjectMemberRequest request = buildAddRequest();
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectMemberManager.addProjectMember(request))
                .isInstanceOf(NoAccessException.class);

        verify(projectRetrieveService, never()).checkProjectExistenceWithState(anyString(), anyString(), any(ProjectStateType.class));
        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_kick_project_member_assign_passive_ownership_and_initialize_activity() {
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectMemberRetrieveService.retrieve(PROJECT_MEMBER_ID)).thenReturn(projectMemberDto);
        when(projectMemberService.removeProjectMember(PROJECT_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = projectMemberManager.kickProjectMember(PROJECT_MEMBER_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectMemberService, passiveService, projectMemberActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, PROJECT_ID);
        inOrder.verify(projectMemberService).removeProjectMember(PROJECT_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, CALLER);
        inOrder.verify(projectMemberActivityService).initializeProjectMemberRemovedActivity(CALLER, SESSION_ID, projectMemberDto);
    }

    @Test
    void should_throw_exception_when_kicking_without_project_or_workspace_admin_access() {
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID);
        when(projectMemberRetrieveService.retrieve(PROJECT_MEMBER_ID)).thenReturn(projectMemberDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectMemberManager.kickProjectMember(PROJECT_MEMBER_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberService, passiveService);
    }

    @ParameterizedTest
    @EnumSource(value = ProjectJoinMethodType.class, names = "FROM_PROJECT_ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void should_join_project_as_member_and_initialize_activity_when_join_method_does_not_need_project_admin(ProjectJoinMethodType joinMethod) {
        ProjectDto projectDto = buildProject(joinMethod);
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectMemberService.addProjectMember(any(ProjectMemberAddVo.class))).thenReturn(projectMemberDto);

        BaseResponse response = projectMemberManager.joinProject(PROJECT_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<ProjectMemberAddVo> voCaptor = ArgumentCaptor.forClass(ProjectMemberAddVo.class);
        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(workspaceValidator, never()).validateWorkspaceRoles(anyString(), anyString(), any());
        verify(projectMemberService).addProjectMember(voCaptor.capture());
        ProjectMemberAddVo projectMemberAddVo = voCaptor.getValue();
        assertThat(projectMemberAddVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(projectMemberAddVo.getAccountId()).isEqualTo(CALLER);
        assertThat(projectMemberAddVo.getRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
        verify(projectMemberActivityService).initializeProjectMemberJoinedActivity(CALLER, SESSION_ID, projectMemberDto);
    }

    @Test
    void should_join_project_that_needs_project_admin_when_account_is_workspace_admin_or_owner() {
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);

        projectMemberManager.joinProject(PROJECT_ID);

        InOrder inOrder = Mockito.inOrder(workspaceValidator, projectMemberService);
        inOrder.verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateWorkspaceRoles(CALLER, WORKSPACE_ID, WORKSPACE_ADMIN_ROLES);
        inOrder.verify(projectMemberService).addProjectMember(any(ProjectMemberAddVo.class));
    }

    @Test
    void should_throw_exception_when_joining_project_that_needs_project_admin_as_workspace_member() {
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateWorkspaceRoles(CALLER, WORKSPACE_ID, WORKSPACE_ADMIN_ROLES);

        assertThatThrownBy(() -> projectMemberManager.joinProject(PROJECT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_throw_exception_when_joining_project_without_workspace_access() {
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.ON_DEMAND);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.joinProject(PROJECT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_leave_project_assign_passive_ownership_and_initialize_activity() {
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectMemberRetrieveService.retrieve(CALLER, PROJECT_ID)).thenReturn(projectMemberDto);
        when(projectMemberService.removeProjectMember(PROJECT_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = projectMemberManager.leaveProject(PROJECT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectMemberService, passiveService, projectMemberActivityService);
        inOrder.verify(projectMemberService).removeProjectMember(PROJECT_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, CALLER);
        inOrder.verify(projectMemberActivityService).initializeProjectMemberLeftActivity(CALLER, SESSION_ID, projectMemberDto);
    }

    @Test
    void should_throw_exception_when_leaving_project_the_account_is_not_member_of() {
        when(projectMemberRetrieveService.retrieve(CALLER, PROJECT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> projectMemberManager.leaveProject(PROJECT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberService, passiveService);
    }

    @Test
    void should_retrieve_project_members_after_project_access_check() {
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID);
        Page<ProjectMemberDto> projectMemberDtoPage = new PageImpl<>(List.of(projectMemberDto));
        when(projectMemberListingService.retrieveProjectMembers(PROJECT_ID, 1)).thenReturn(projectMemberDtoPage);

        ProjectMemberListingResponse response = projectMemberManager.retrieveProjectMembers(PROJECT_ID, 1);

        assertThat(response.getProjectMemberDtoList().getContent()).containsExactly(projectMemberDto);
        verify(projectAccessValidator).validateProjectAccess(CALLER, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_project_members_without_project_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(CALLER, PROJECT_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveProjectMembers(PROJECT_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberListingService);
    }

    @Test
    void should_need_project_access_in_workspace_and_list_only_that_project() {
        Page<ProjectMemberDto> emptyPage = Page.empty();
        when(projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(PROJECT_ID), 3)).thenReturn(emptyPage);

        ProjectMemberListingResponse response = projectMemberManager.retrieveMembersOfProjectInWorkspace(WORKSPACE_ID, PROJECT_ID, 3);

        assertThat(response.getProjectMemberDtoList().getContent()).isEmpty();
        verify(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, PROJECT_ID);
        verify(projectMemberListingService).retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(PROJECT_ID), 3);
    }

    @Test
    void should_refuse_one_project_without_project_access_before_the_listing() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveMembersOfProjectInWorkspace(WORKSPACE_ID, PROJECT_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberListingService);
    }

    @Test
    void should_list_members_of_every_project_the_caller_is_member_of_in_the_workspace() {
        List<ProjectMemberDto> membershipsOfCaller = List.of(buildMembership(PROJECT_ID), buildMembership(SECOND_PROJECT_ID));
        Page<ProjectMemberDto> emptyPage = Page.empty();
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(CALLER, WORKSPACE_ID)).thenReturn(membershipsOfCaller);
        when(projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(PROJECT_ID, SECOND_PROJECT_ID), 0)).thenReturn(emptyPage);

        projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(WORKSPACE_ID, 0);

        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(projectMemberListingService).retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(PROJECT_ID, SECOND_PROJECT_ID), 0);
    }

    @Test
    void should_throw_exception_when_listing_members_of_every_project_without_workspace_access() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(WORKSPACE_ID, 0))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService, projectMemberListingService);
    }

    @Test
    void should_retrieve_memberships_of_caller_in_workspace() {
        ProjectDto projectDto = buildProject(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        CurrentAccountProjectMembershipDto membership = new CurrentAccountProjectMembershipDto();
        membership.setProject(projectDto);
        List<CurrentAccountProjectMembershipDto> membershipsOfCaller = List.of(membership);
        when(projectMemberRetrieveService.retrieveCurrentAccountProjectMembershipsInOrderOfAccount(CALLER, WORKSPACE_ID)).thenReturn(membershipsOfCaller);

        CurrentAccountProjectMembershipsResponse response = projectMemberManager.retrieveMemberships(WORKSPACE_ID);

        assertThat(response.getCurrentAccountProjectMembershipDtoList()).isSameAs(membershipsOfCaller);
        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(projectMediaService).fillProfilePictures(List.of(projectDto));
    }

    @Test
    void should_star_project_in_workspace_of_membership() {
        ProjectMemberDto membership = buildMembershipInWorkspace();
        when(projectMemberRetrieveService.retrieve(CALLER, PROJECT_ID)).thenReturn(membership);

        projectMemberManager.starProject(PROJECT_ID);

        verify(projectMemberService).changeStarOfProjectMembership(CALLER, WORKSPACE_ID, PROJECT_ID, true);
        verifyNoInteractions(projectMemberActivityService);
    }

    @Test
    void should_unstar_project_in_workspace_of_membership() {
        ProjectMemberDto membership = buildMembershipInWorkspace();
        when(projectMemberRetrieveService.retrieve(CALLER, PROJECT_ID)).thenReturn(membership);

        projectMemberManager.unstarProject(PROJECT_ID);

        verify(projectMemberService).changeStarOfProjectMembership(CALLER, WORKSPACE_ID, PROJECT_ID, false);
        verifyNoInteractions(projectMemberActivityService);
    }

    @Test
    void should_throw_exception_when_starring_project_without_membership() {
        when(projectMemberRetrieveService.retrieve(CALLER, PROJECT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> projectMemberManager.starProject(PROJECT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_reorder_memberships_of_caller() {
        ProjectMembershipReorderRequest request = buildReorderRequest();

        projectMemberManager.reorderMemberships(request);

        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(projectMemberService).reorderProjectMemberships(CALLER, WORKSPACE_ID, List.of(SECOND_PROJECT_ID, PROJECT_ID));
    }

    @Test
    void should_throw_exception_when_reordering_memberships_without_workspace_access() {
        ProjectMembershipReorderRequest request = buildReorderRequest();
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.reorderMemberships(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_throw_exception_when_retrieving_memberships_without_workspace_access() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveMemberships(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    private ProjectMembershipReorderRequest buildReorderRequest() {
        ProjectMembershipReorderRequest request = new ProjectMembershipReorderRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setOrderedProjectIds(List.of(SECOND_PROJECT_ID, PROJECT_ID));
        return request;
    }

    private ProjectMemberDto buildMembershipInWorkspace() {
        ProjectMemberDto membership = buildMembership(PROJECT_ID);
        membership.setWorkspaceId(WORKSPACE_ID);
        return membership;
    }

    private AddProjectMemberRequest buildAddRequest() {
        AddProjectMemberRequest request = new AddProjectMemberRequest();
        request.setAccountId(NEW_MEMBER_ACCOUNT_ID);
        request.setProjectId(PROJECT_ID);
        request.setRole(ProjectMemberRoleType.MEMBER);
        return request;
    }

    private ProjectDto buildProject(ProjectJoinMethodType joinMethod) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        projectDto.setJoinMethod(joinMethod);
        return projectDto;
    }

    private ProjectMemberDto buildMembership(String projectId) {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setProjectMemberId(PROJECT_MEMBER_ID);
        projectMemberDto.setAccountId(CALLER);
        projectMemberDto.setWorkspaceId(WORKSPACE_ID);
        projectMemberDto.setProjectId(projectId);
        return projectMemberDto;
    }
}

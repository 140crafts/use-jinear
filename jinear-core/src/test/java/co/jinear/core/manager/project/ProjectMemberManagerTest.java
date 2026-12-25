package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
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
    private static final String TEAM_ID = "team-1";
    private static final String SECOND_TEAM_ID = "team-2";
    private static final String TEAM_MEMBER_ID = "team-member-1";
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
                projectMemberActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
    }

    @Test
    void should_add_team_member_to_active_team_after_admin_check_and_initialize_activity() {
        AddTeamMemberRequest request = buildAddRequest();
        TeamDto teamDto = buildTeam(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, TEAM_ID, ProjectStateType.ACTIVE)).thenReturn(true);
        when(projectMemberConverter.map(request)).thenReturn(projectMemberAddVo);
        when(projectMemberService.addProjectMember(projectMemberAddVo)).thenReturn(teamMemberDto);

        BaseResponse response = projectMemberManager.addProjectMember(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectRetrieveService, projectMemberService, projectMemberActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);
        inOrder.verify(projectRetrieveService).checkProjectExistenceWithState(WORKSPACE_ID, TEAM_ID, ProjectStateType.ACTIVE);
        inOrder.verify(projectMemberService).addProjectMember(projectMemberAddVo);
        inOrder.verify(projectMemberActivityService).initializeProjectMemberAddedActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_throw_exception_when_adding_member_to_team_that_is_not_active() {
        AddTeamMemberRequest request = buildAddRequest();
        TeamDto teamDto = buildTeam(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, TEAM_ID, ProjectStateType.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> projectMemberManager.addProjectMember(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberConverter, projectMemberService);
    }

    @Test
    void should_throw_exception_when_adding_member_without_team_or_workspace_admin_access() {
        AddTeamMemberRequest request = buildAddRequest();
        TeamDto teamDto = buildTeam(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> projectMemberManager.addProjectMember(request))
                .isInstanceOf(NoAccessException.class);

        verify(projectRetrieveService, never()).checkProjectExistenceWithState(anyString(), anyString(), any(ProjectStateType.class));
        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_kick_team_member_assign_passive_ownership_and_initialize_activity() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectMemberRetrieveService.retrieve(TEAM_MEMBER_ID)).thenReturn(teamMemberDto);
        when(projectMemberService.removeProjectMember(TEAM_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = projectMemberManager.kickProjectMember(TEAM_MEMBER_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectMemberService, passiveService, projectMemberActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);
        inOrder.verify(projectMemberService).removeProjectMember(TEAM_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, CALLER);
        inOrder.verify(projectMemberActivityService).initializeProjectMemberRemovedActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_throw_exception_when_kicking_without_team_or_workspace_admin_access() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(projectMemberRetrieveService.retrieve(TEAM_MEMBER_ID)).thenReturn(teamMemberDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> projectMemberManager.kickProjectMember(TEAM_MEMBER_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberService, passiveService);
    }

    @ParameterizedTest
    @EnumSource(value = ProjectJoinMethodType.class, names = "FROM_PROJECT_ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void should_join_team_as_member_and_initialize_activity_when_join_method_does_not_need_team_admin(ProjectJoinMethodType joinMethod) {
        TeamDto teamDto = buildTeam(joinMethod);
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(projectMemberService.addProjectMember(any(ProjectMemberAddVo.class))).thenReturn(teamMemberDto);

        BaseResponse response = projectMemberManager.joinProject(TEAM_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<ProjectMemberAddVo> voCaptor = ArgumentCaptor.forClass(ProjectMemberAddVo.class);
        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(workspaceValidator, never()).validateWorkspaceRoles(anyString(), anyString(), any());
        verify(projectMemberService).addProjectMember(voCaptor.capture());
        ProjectMemberAddVo projectMemberAddVo = voCaptor.getValue();
        assertThat(projectMemberAddVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(projectMemberAddVo.getAccountId()).isEqualTo(CALLER);
        assertThat(projectMemberAddVo.getRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
        verify(projectMemberActivityService).initializeProjectMemberJoinedActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_join_team_that_needs_team_admin_when_account_is_workspace_admin_or_owner() {
        TeamDto teamDto = buildTeam(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);

        projectMemberManager.joinProject(TEAM_ID);

        InOrder inOrder = Mockito.inOrder(workspaceValidator, projectMemberService);
        inOrder.verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateWorkspaceRoles(CALLER, WORKSPACE_ID, WORKSPACE_ADMIN_ROLES);
        inOrder.verify(projectMemberService).addProjectMember(any(ProjectMemberAddVo.class));
    }

    @Test
    void should_throw_exception_when_joining_team_that_needs_team_admin_as_workspace_member() {
        TeamDto teamDto = buildTeam(ProjectJoinMethodType.FROM_PROJECT_ADMIN);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateWorkspaceRoles(CALLER, WORKSPACE_ID, WORKSPACE_ADMIN_ROLES);

        assertThatThrownBy(() -> projectMemberManager.joinProject(TEAM_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_throw_exception_when_joining_team_without_workspace_access() {
        TeamDto teamDto = buildTeam(ProjectJoinMethodType.ON_DEMAND);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.joinProject(TEAM_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_leave_team_assign_passive_ownership_and_initialize_activity() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectMemberRetrieveService.retrieve(CALLER, TEAM_ID)).thenReturn(teamMemberDto);
        when(projectMemberService.removeProjectMember(TEAM_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = projectMemberManager.leaveProject(TEAM_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectMemberService, passiveService, projectMemberActivityService);
        inOrder.verify(projectMemberService).removeProjectMember(TEAM_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, CALLER);
        inOrder.verify(projectMemberActivityService).initializeProjectMemberLeftActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_throw_exception_when_leaving_team_the_account_is_not_member_of() {
        when(projectMemberRetrieveService.retrieve(CALLER, TEAM_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> projectMemberManager.leaveProject(TEAM_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberService, passiveService);
    }

    @Test
    void should_retrieve_team_members_after_team_access_check() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        Page<TeamMemberDto> teamMemberDtoPage = new PageImpl<>(List.of(teamMemberDto));
        when(projectMemberListingService.retrieveProjectMembers(TEAM_ID, 1)).thenReturn(teamMemberDtoPage);

        TeamMemberListingResponse response = projectMemberManager.retrieveProjectMembers(TEAM_ID, 1);

        assertThat(response.getTeamMemberDtoList().getContent()).containsExactly(teamMemberDto);
        verify(projectAccessValidator).validateProjectAccess(CALLER, TEAM_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_team_members_without_team_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(CALLER, TEAM_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveProjectMembers(TEAM_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberListingService);
    }

    @Test
    void should_need_team_access_in_workspace_and_list_only_that_team() {
        Page<TeamMemberDto> emptyPage = Page.empty();
        when(projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID), 3)).thenReturn(emptyPage);

        TeamMemberListingResponse response = projectMemberManager.retrieveMembersOfProjectInWorkspace(WORKSPACE_ID, TEAM_ID, 3);

        assertThat(response.getTeamMemberDtoList().getContent()).isEmpty();
        verify(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, TEAM_ID);
        verify(projectMemberListingService).retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID), 3);
    }

    @Test
    void should_refuse_one_team_without_team_access_before_the_listing() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveMembersOfProjectInWorkspace(WORKSPACE_ID, TEAM_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMemberListingService);
    }

    @Test
    void should_list_members_of_every_team_the_caller_is_member_of_in_the_workspace() {
        List<TeamMemberDto> membershipsOfCaller = List.of(buildMembership(TEAM_ID), buildMembership(SECOND_TEAM_ID));
        Page<TeamMemberDto> emptyPage = Page.empty();
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(CALLER, WORKSPACE_ID)).thenReturn(membershipsOfCaller);
        when(projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID, SECOND_TEAM_ID), 0)).thenReturn(emptyPage);

        projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(WORKSPACE_ID, 0);

        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(projectMemberListingService).retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID, SECOND_TEAM_ID), 0);
    }

    @Test
    void should_throw_exception_when_listing_members_of_every_team_without_workspace_access() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveMembersOfEveryProjectOfCurrentAccountInWorkspace(WORKSPACE_ID, 0))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService, projectMemberListingService);
    }

    @Test
    void should_retrieve_memberships_of_caller_in_workspace() {
        List<TeamMemberDto> membershipsOfCaller = List.of(buildMembership(TEAM_ID));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(CALLER, WORKSPACE_ID)).thenReturn(membershipsOfCaller);

        TeamMembershipsResponse response = projectMemberManager.retrieveMemberships(WORKSPACE_ID);

        assertThat(response.getTeamMemberDtoList()).isSameAs(membershipsOfCaller);
        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_memberships_without_workspace_access() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> projectMemberManager.retrieveMemberships(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    private AddTeamMemberRequest buildAddRequest() {
        AddTeamMemberRequest request = new AddTeamMemberRequest();
        request.setAccountId(NEW_MEMBER_ACCOUNT_ID);
        request.setTeamId(TEAM_ID);
        request.setRole(ProjectMemberRoleType.MEMBER);
        return request;
    }

    private TeamDto buildTeam(ProjectJoinMethodType joinMethod) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        teamDto.setJoinMethod(joinMethod);
        return teamDto;
    }

    private TeamMemberDto buildMembership(String teamId) {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamMemberId(TEAM_MEMBER_ID);
        teamMemberDto.setAccountId(CALLER);
        teamMemberDto.setWorkspaceId(WORKSPACE_ID);
        teamMemberDto.setTeamId(teamId);
        return teamMemberDto;
    }
}

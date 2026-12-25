package co.jinear.core.manager.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.management.AdminTeamMemberAddRequest;
import co.jinear.core.model.request.management.AdminTeamRenameRequest;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamResponse;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.project.ProjectDeleteService;
import co.jinear.core.service.project.ProjectInitializeService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectUpdateService;
import co.jinear.core.service.project.member.ProjectMemberListingService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminProjectManagerTest extends BaseTest {

    private static final String ADMIN_ACCOUNT_ID = "admin-account-1";
    private static final String TARGET_ACCOUNT_ID = "target-account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TEAM_MEMBER_ID = "team-member-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectInitializeService projectInitializeService;
    @Mock
    private ProjectInitializeVoConverter projectInitializeVoConverter;
    @Mock
    private ProjectUpdateService projectUpdateService;
    @Mock
    private ProjectDeleteService projectDeleteService;
    @Mock
    private ProjectMemberListingService projectMemberListingService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private AdminProjectManager adminProjectManager;

    @BeforeEach
    void setUp() {
        adminProjectManager = new AdminProjectManager(
                sessionInfoService,
                projectRetrieveService,
                projectInitializeService,
                projectInitializeVoConverter,
                projectUpdateService,
                projectDeleteService,
                projectMemberListingService,
                projectMemberRetrieveService,
                projectMemberService,
                workspaceRetrieveService,
                workspaceMemberRetrieveService,
                workspaceMemberService,
                accountRetrieveService
        );
    }

    @Test
    void should_retrieve_workspace_teams_after_the_workspace_is_checked() {
        TeamDto teamDto = new TeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveWorkspaceProjects(WORKSPACE_ID)).thenReturn(List.of(teamDto));

        TeamListingResponse response = adminProjectManager.retrieveWorkspaceProjects(WORKSPACE_ID);

        assertThat(response.getTeamDtoList()).containsExactly(teamDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceRetrieveService, projectRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(projectRetrieveService).retrieveWorkspaceProjects(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_teams_when_workspace_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThatThrownBy(() -> adminProjectManager.retrieveWorkspaceProjects(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectRetrieveService);
    }

    @Test
    void should_initialize_team_initialized_by_the_admin_after_the_workspace_is_checked() {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        TeamDto teamDto = new TeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectInitializeVoConverter.map(request, ADMIN_ACCOUNT_ID)).thenReturn(projectInitializeVo);
        when(projectInitializeService.initializeProject(projectInitializeVo)).thenReturn(teamDto);

        TeamResponse response = adminProjectManager.initializeProject(request);

        assertThat(response.getTeamDto()).isSameAs(teamDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceRetrieveService, projectInitializeVoConverter, projectInitializeService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(projectInitializeVoConverter).map(request, ADMIN_ACCOUNT_ID);
        inOrder.verify(projectInitializeService).initializeProject(projectInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_initialize_team_when_workspace_does_not_exist() {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThatThrownBy(() -> adminProjectManager.initializeProject(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectInitializeVoConverter, projectInitializeService);
    }

    @Test
    void should_rename_team() {
        AdminTeamRenameRequest request = new AdminTeamRenameRequest();
        request.setName("Renamed");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminProjectManager.renameProject(TEAM_ID, request);

        assertThat(response).isNotNull();
        verify(projectUpdateService).updateProjectName(TEAM_ID, "Renamed");
    }

    @Test
    void should_delete_team_on_behalf_of_the_admin() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminProjectManager.deleteProject(TEAM_ID);

        assertThat(response).isNotNull();
        verify(projectDeleteService).deleteProject(TEAM_ID, ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_retrieve_team_members_after_the_team_is_checked() {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        Page<TeamMemberDto> teamMemberDtoPage = new PageImpl<>(List.of(teamMemberDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectMemberListingService.retrieveProjectMembers(TEAM_ID, 1)).thenReturn(teamMemberDtoPage);

        TeamMemberListingResponse response = adminProjectManager.retrieveProjectMembers(TEAM_ID, 1);

        assertThat(response.getTeamMemberDtoList().getContent()).containsExactly(teamMemberDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectRetrieveService, projectMemberListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectRetrieveService).retrieveProject(TEAM_ID);
        inOrder.verify(projectMemberListingService).retrieveProjectMembers(TEAM_ID, 1);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_team_members_when_team_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(projectRetrieveService).retrieveProject(TEAM_ID);

        assertThatThrownBy(() -> adminProjectManager.retrieveProjectMembers(TEAM_ID, 0))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberListingService);
    }

    @Test
    void should_add_team_member_when_account_is_a_workspace_member_and_not_a_team_member() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(projectMemberRetrieveService.isAccountProjectMember(TARGET_ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        BaseResponse response = adminProjectManager.addProjectMember(TEAM_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<ProjectMemberAddVo> captor = ArgumentCaptor.forClass(ProjectMemberAddVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectRetrieveService, accountRetrieveService, workspaceMemberService, projectMemberRetrieveService, projectMemberService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectRetrieveService).retrieveProject(TEAM_ID);
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(workspaceMemberService).validateAccountWorkspaceMember(TARGET_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).isAccountProjectMember(TARGET_ACCOUNT_ID, TEAM_ID);
        inOrder.verify(projectMemberService).addProjectMember(captor.capture());
        inOrder.verifyNoMoreInteractions();
        ProjectMemberAddVo addVo = captor.getValue();
        assertThat(addVo.getAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(addVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(addVo.getRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
    }

    @Test
    void should_not_add_team_member_when_account_is_not_a_workspace_member() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceMemberService).validateAccountWorkspaceMember(TARGET_ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> adminProjectManager.addProjectMember(TEAM_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberService, projectMemberRetrieveService);
    }

    @Test
    void should_not_add_team_member_when_account_is_already_a_team_member() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(projectMemberRetrieveService.isAccountProjectMember(TARGET_ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        assertThatThrownBy(() -> adminProjectManager.addProjectMember(TEAM_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.account-already-member");

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_not_add_team_member_when_account_does_not_exist() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminProjectManager.addProjectMember(TEAM_ID, request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceMemberService, projectMemberService);
    }

    @Test
    void should_remove_team_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminProjectManager.removeProjectMember(TEAM_MEMBER_ID);

        assertThat(response).isNotNull();
        verify(projectMemberService).removeProjectMember(TEAM_MEMBER_ID);
    }

    private AdminTeamMemberAddRequest memberAddRequest() {
        AdminTeamMemberAddRequest request = new AdminTeamMemberAddRequest();
        request.setAccountId(TARGET_ACCOUNT_ID);
        request.setRole(ProjectMemberRoleType.ADMIN);
        return request;
    }
}

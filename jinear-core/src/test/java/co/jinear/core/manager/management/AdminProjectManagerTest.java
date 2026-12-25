package co.jinear.core.manager.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.management.AdminProjectMemberAddRequest;
import co.jinear.core.model.request.management.AdminProjectRenameRequest;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.response.project.ProjectResponse;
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
    private static final String PROJECT_ID = "project-1";
    private static final String PROJECT_MEMBER_ID = "project-member-1";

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
    void should_retrieve_workspace_projects_after_the_workspace_is_checked() {
        ProjectDto projectDto = new ProjectDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveWorkspaceProjects(WORKSPACE_ID)).thenReturn(List.of(projectDto));

        ProjectListingResponse response = adminProjectManager.retrieveWorkspaceProjects(WORKSPACE_ID);

        assertThat(response.getProjectDtoList()).containsExactly(projectDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceRetrieveService, projectRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(projectRetrieveService).retrieveWorkspaceProjects(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_projects_when_workspace_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThatThrownBy(() -> adminProjectManager.retrieveWorkspaceProjects(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectRetrieveService);
    }

    @Test
    void should_initialize_project_initialized_by_the_admin_after_the_workspace_is_checked() {
        ProjectInitializeRequest request = new ProjectInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        ProjectDto projectDto = new ProjectDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectInitializeVoConverter.map(request, ADMIN_ACCOUNT_ID)).thenReturn(projectInitializeVo);
        when(projectInitializeService.initializeProject(projectInitializeVo)).thenReturn(projectDto);

        ProjectResponse response = adminProjectManager.initializeProject(request);

        assertThat(response.getProjectDto()).isSameAs(projectDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceRetrieveService, projectInitializeVoConverter, projectInitializeService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(projectInitializeVoConverter).map(request, ADMIN_ACCOUNT_ID);
        inOrder.verify(projectInitializeService).initializeProject(projectInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_initialize_project_when_workspace_does_not_exist() {
        ProjectInitializeRequest request = new ProjectInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThatThrownBy(() -> adminProjectManager.initializeProject(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectInitializeVoConverter, projectInitializeService);
    }

    @Test
    void should_rename_project() {
        AdminProjectRenameRequest request = new AdminProjectRenameRequest();
        request.setName("Renamed");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminProjectManager.renameProject(PROJECT_ID, request);

        assertThat(response).isNotNull();
        verify(projectUpdateService).updateProjectName(PROJECT_ID, "Renamed");
    }

    @Test
    void should_delete_project_on_behalf_of_the_admin() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminProjectManager.deleteProject(PROJECT_ID);

        assertThat(response).isNotNull();
        verify(projectDeleteService).deleteProject(PROJECT_ID, ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_retrieve_project_members_after_the_project_is_checked() {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        Page<ProjectMemberDto> projectMemberDtoPage = new PageImpl<>(List.of(projectMemberDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectMemberListingService.retrieveProjectMembers(PROJECT_ID, 1)).thenReturn(projectMemberDtoPage);

        ProjectMemberListingResponse response = adminProjectManager.retrieveProjectMembers(PROJECT_ID, 1);

        assertThat(response.getProjectMemberDtoList().getContent()).containsExactly(projectMemberDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectRetrieveService, projectMemberListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectRetrieveService).retrieveProject(PROJECT_ID);
        inOrder.verify(projectMemberListingService).retrieveProjectMembers(PROJECT_ID, 1);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_project_members_when_project_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(projectRetrieveService).retrieveProject(PROJECT_ID);

        assertThatThrownBy(() -> adminProjectManager.retrieveProjectMembers(PROJECT_ID, 0))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectMemberListingService);
    }

    @Test
    void should_add_project_member_when_account_is_a_workspace_member_and_not_a_project_member() {
        AdminProjectMemberAddRequest request = memberAddRequest();
        ProjectDto projectDto = new ProjectDto();
        projectDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectMemberRetrieveService.isAccountProjectMember(TARGET_ACCOUNT_ID, PROJECT_ID)).thenReturn(false);

        BaseResponse response = adminProjectManager.addProjectMember(PROJECT_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<ProjectMemberAddVo> captor = ArgumentCaptor.forClass(ProjectMemberAddVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectRetrieveService, accountRetrieveService, workspaceMemberService, projectMemberRetrieveService, projectMemberService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectRetrieveService).retrieveProject(PROJECT_ID);
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(workspaceMemberService).validateAccountWorkspaceMember(TARGET_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).isAccountProjectMember(TARGET_ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectMemberService).addProjectMember(captor.capture());
        inOrder.verifyNoMoreInteractions();
        ProjectMemberAddVo addVo = captor.getValue();
        assertThat(addVo.getAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(addVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(addVo.getRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
    }

    @Test
    void should_not_add_project_member_when_account_is_not_a_workspace_member() {
        AdminProjectMemberAddRequest request = memberAddRequest();
        ProjectDto projectDto = new ProjectDto();
        projectDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceMemberService).validateAccountWorkspaceMember(TARGET_ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> adminProjectManager.addProjectMember(PROJECT_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberService, projectMemberRetrieveService);
    }

    @Test
    void should_not_add_project_member_when_account_is_already_a_project_member() {
        AdminProjectMemberAddRequest request = memberAddRequest();
        ProjectDto projectDto = new ProjectDto();
        projectDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectMemberRetrieveService.isAccountProjectMember(TARGET_ACCOUNT_ID, PROJECT_ID)).thenReturn(true);

        assertThatThrownBy(() -> adminProjectManager.addProjectMember(PROJECT_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.account-already-member");

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void should_not_add_project_member_when_account_does_not_exist() {
        AdminProjectMemberAddRequest request = memberAddRequest();
        ProjectDto projectDto = new ProjectDto();
        projectDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminProjectManager.addProjectMember(PROJECT_ID, request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceMemberService, projectMemberService);
    }

    @Test
    void should_remove_project_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminProjectManager.removeProjectMember(PROJECT_MEMBER_ID);

        assertThat(response).isNotNull();
        verify(projectMemberService).removeProjectMember(PROJECT_MEMBER_ID);
    }

    private AdminProjectMemberAddRequest memberAddRequest() {
        AdminProjectMemberAddRequest request = new AdminProjectMemberAddRequest();
        request.setAccountId(TARGET_ACCOUNT_ID);
        request.setRole(ProjectMemberRoleType.ADMIN);
        return request;
    }
}

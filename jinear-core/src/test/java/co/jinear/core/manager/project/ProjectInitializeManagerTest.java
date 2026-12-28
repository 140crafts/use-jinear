package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.response.project.ProjectResponse;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectInitializeService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectInitializeManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private ProjectInitializeService projectInitializeService;
    @Mock
    private ProjectInitializeVoConverter projectInitializeVoConverter;
    @Mock
    private ProjectActivityService projectActivityService;

    private ProjectInitializeManager projectInitializeManager;

    @BeforeEach
    void setUp() {
        projectInitializeManager = new ProjectInitializeManager(
                sessionInfoService,
                workspaceValidator,
                workspaceTierValidator,
                projectInitializeService,
                projectInitializeVoConverter,
                projectActivityService
        );
    }

    @Test
    void should_initialize_project_visible_to_all_members_without_tier_check_and_initialize_activity() {
        ProjectInitializeRequest request = buildRequest(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        ProjectDto projectDto = new ProjectDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectInitializeVoConverter.map(request, ACCOUNT_ID)).thenReturn(projectInitializeVo);
        when(projectInitializeService.initializeProject(projectInitializeVo)).thenReturn(projectDto);

        ProjectResponse response = projectInitializeManager.initializeProject(request);

        assertThat(response.getProjectDto()).isSameAs(projectDto);
        Mockito.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        Mockito.verify(projectActivityService).initializeProjectInitializedActivity(ACCOUNT_ID, SESSION_ID, projectDto);
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_check_tier_before_initializing_project_with_restricted_task_visibility() {
        ProjectInitializeRequest request = buildRequest(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        ProjectDto projectDto = new ProjectDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectInitializeVoConverter.map(request, ACCOUNT_ID)).thenReturn(projectInitializeVo);
        when(projectInitializeService.initializeProject(projectInitializeVo)).thenReturn(projectDto);

        ProjectResponse response = projectInitializeManager.initializeProject(request);

        assertThat(response.getProjectDto()).isSameAs(projectDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, workspaceTierValidator, projectInitializeService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceTierValidator).validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(WORKSPACE_ID);
        inOrder.verify(projectInitializeService).initializeProject(projectInitializeVo);
    }

    @Test
    void should_throw_exception_when_workspace_tier_has_no_restricted_task_visibility() {
        ProjectInitializeRequest request = buildRequest(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(WORKSPACE_ID);

        assertThatThrownBy(() -> projectInitializeManager.initializeProject(request))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(projectInitializeVoConverter, projectInitializeService, projectActivityService);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        ProjectInitializeRequest request = buildRequest(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> projectInitializeManager.initializeProject(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceTierValidator, projectInitializeVoConverter, projectInitializeService, projectActivityService);
    }

    private ProjectInitializeRequest buildRequest(ProjectTaskVisibilityType taskVisibility) {
        ProjectInitializeRequest request = new ProjectInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setName("Design Ops");
        request.setTag("DSG");
        request.setUsername("design-ops");
        request.setTaskVisibility(taskVisibility);
        return request;
    }
}

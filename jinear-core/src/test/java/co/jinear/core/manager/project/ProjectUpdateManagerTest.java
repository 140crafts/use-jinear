package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.project.ProjectIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectUpdateService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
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

class ProjectUpdateManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String PROJECT_ID = "project-1";
    private static final String ICON_COLOR = "ff8800";
    private static final AppIconEnumType ICON = AppIconEnumType.values()[0];

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private ProjectUpdateService projectUpdateService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectActivityService projectActivityService;
    @Mock
    private ColorValidator colorValidator;

    private ProjectUpdateManager projectUpdateManager;

    @BeforeEach
    void setUp() {
        projectUpdateManager = new ProjectUpdateManager(sessionInfoService, projectAccessValidator, workspaceTierValidator, projectUpdateService, projectRetrieveService, projectActivityService, colorValidator);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_update_task_visibility_after_admin_and_tier_checks_and_initialize_activity_with_project_before_update() {
        ProjectDto projectDtoBeforeUpdate = new ProjectDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDtoBeforeUpdate);

        BaseResponse response = projectUpdateManager.updateProjectTaskVisibilityType(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, workspaceTierValidator, projectRetrieveService, projectUpdateService, projectActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(workspaceTierValidator).validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(PROJECT_ID);
        inOrder.verify(projectRetrieveService).retrieveProject(PROJECT_ID);
        inOrder.verify(projectUpdateService).updateProjectTaskVisibilityType(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        inOrder.verify(projectActivityService).initializeProjectTaskVisibilityTypeChangedActivity(ACCOUNT_ID, SESSION_ID, projectDtoBeforeUpdate, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
    }

    @Test
    void should_change_icon_and_icon_color_after_admin_and_color_checks_and_initialize_activities() {
        ProjectDto projectDtoBeforeChange = new ProjectDto();
        ProjectDto projectDtoAfterChange = new ProjectDto();
        ProjectIconAndIconColorChangeRequest request = buildIconRequest();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDtoBeforeChange);
        when(projectUpdateService.changeProjectIconAndIconColor(PROJECT_ID, ICON, ICON_COLOR)).thenReturn(projectDtoAfterChange);

        BaseResponse response = projectUpdateManager.changeProjectIconAndIconColor(PROJECT_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, colorValidator, projectRetrieveService, projectUpdateService, projectActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(colorValidator).validateHexColorIfPresent(ICON_COLOR);
        inOrder.verify(projectRetrieveService).retrieveProject(PROJECT_ID);
        inOrder.verify(projectUpdateService).changeProjectIconAndIconColor(PROJECT_ID, ICON, ICON_COLOR);
        inOrder.verify(projectActivityService).initializeProjectIconAndIconColorChangedActivities(ACCOUNT_ID, SESSION_ID, projectDtoBeforeChange, projectDtoAfterChange);
    }

    @Test
    void should_throw_exception_when_changing_icon_without_project_admin_access() {
        ProjectIconAndIconColorChangeRequest request = buildIconRequest();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectUpdateManager.changeProjectIconAndIconColor(PROJECT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(colorValidator, projectUpdateService, projectActivityService);
    }

    @Test
    void should_throw_exception_when_icon_color_is_not_a_hex_color() {
        ProjectIconAndIconColorChangeRequest request = buildIconRequest();
        doThrow(new BusinessException()).when(colorValidator).validateHexColorIfPresent(ICON_COLOR);

        assertThatThrownBy(() -> projectUpdateManager.changeProjectIconAndIconColor(PROJECT_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectUpdateService, projectActivityService);
    }

    @Test
    void should_throw_exception_when_updating_task_visibility_without_project_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectTaskVisibilityType(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceTierValidator, projectUpdateService, projectActivityService);
    }

    @Test
    void should_throw_exception_when_workspace_tier_has_no_restricted_task_visibility() {
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(PROJECT_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectTaskVisibilityType(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(projectUpdateService, projectActivityService);
    }

    @Test
    void should_update_project_state_after_admin_check_and_initialize_activity_with_project_before_update() {
        ProjectDto projectDtoBeforeUpdate = new ProjectDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDtoBeforeUpdate);

        BaseResponse response = projectUpdateManager.updateProjectState(PROJECT_ID, ProjectStateType.ARCHIVED);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectRetrieveService, projectUpdateService, projectActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectRetrieveService).retrieveProject(PROJECT_ID);
        inOrder.verify(projectUpdateService).updateProjectState(PROJECT_ID, ProjectStateType.ARCHIVED);
        inOrder.verify(projectActivityService).initializeProjectStateChangedActivity(ACCOUNT_ID, SESSION_ID, projectDtoBeforeUpdate, ProjectStateType.ARCHIVED);
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_throw_exception_when_updating_project_state_without_project_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectState(PROJECT_ID, ProjectStateType.ACTIVE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectUpdateService, projectActivityService);
    }

    @Test
    void should_update_project_name_after_admin_check() {
        ProjectNameUpdateRequest request = new ProjectNameUpdateRequest();
        request.setName("Renamed Project");

        BaseResponse response = projectUpdateManager.updateProjectName(PROJECT_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectUpdateService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectUpdateService).updateProjectName(PROJECT_ID, "Renamed Project");
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_throw_exception_when_updating_project_name_without_project_admin_access() {
        ProjectNameUpdateRequest request = new ProjectNameUpdateRequest();
        request.setName("Renamed Project");
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectName(PROJECT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectUpdateService);
    }

    private ProjectIconAndIconColorChangeRequest buildIconRequest() {
        ProjectIconAndIconColorChangeRequest request = new ProjectIconAndIconColorChangeRequest();
        request.setIcon(ICON);
        request.setIconColor(ICON_COLOR);
        return request;
    }
}

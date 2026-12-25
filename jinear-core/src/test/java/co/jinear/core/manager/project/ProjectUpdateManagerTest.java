package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.team.TeamNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectUpdateService;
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
    private static final String TEAM_ID = "team-1";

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

    private ProjectUpdateManager projectUpdateManager;

    @BeforeEach
    void setUp() {
        projectUpdateManager = new ProjectUpdateManager(sessionInfoService, projectAccessValidator, workspaceTierValidator, projectUpdateService, projectRetrieveService, projectActivityService);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_update_task_visibility_after_admin_and_tier_checks_and_initialize_activity_with_team_before_update() {
        TeamDto teamDtoBeforeUpdate = new TeamDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDtoBeforeUpdate);

        BaseResponse response = projectUpdateManager.updateProjectTaskVisibilityType(TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, workspaceTierValidator, projectRetrieveService, projectUpdateService, projectActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(workspaceTierValidator).validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(TEAM_ID);
        inOrder.verify(projectRetrieveService).retrieveProject(TEAM_ID);
        inOrder.verify(projectUpdateService).updateProjectTaskVisibilityType(TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        inOrder.verify(projectActivityService).initializeProjectTaskVisibilityTypeChangedActivity(ACCOUNT_ID, SESSION_ID, teamDtoBeforeUpdate, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
    }

    @Test
    void should_throw_exception_when_updating_task_visibility_without_team_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectTaskVisibilityType(TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceTierValidator, projectUpdateService, projectActivityService);
    }

    @Test
    void should_throw_exception_when_workspace_tier_has_no_restricted_task_visibility() {
        doThrow(new WorkspaceExceedsTierLimitsException()).when(workspaceTierValidator).validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(TEAM_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectTaskVisibilityType(TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);

        verifyNoInteractions(projectUpdateService, projectActivityService);
    }

    @Test
    void should_update_team_state_after_admin_check_and_initialize_activity_with_team_before_update() {
        TeamDto teamDtoBeforeUpdate = new TeamDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDtoBeforeUpdate);

        BaseResponse response = projectUpdateManager.updateProjectState(TEAM_ID, ProjectStateType.ARCHIVED);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectRetrieveService, projectUpdateService, projectActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(projectRetrieveService).retrieveProject(TEAM_ID);
        inOrder.verify(projectUpdateService).updateProjectState(TEAM_ID, ProjectStateType.ARCHIVED);
        inOrder.verify(projectActivityService).initializeProjectStateChangedActivity(ACCOUNT_ID, SESSION_ID, teamDtoBeforeUpdate, ProjectStateType.ARCHIVED);
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_throw_exception_when_updating_team_state_without_team_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectState(TEAM_ID, ProjectStateType.ACTIVE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectUpdateService, projectActivityService);
    }

    @Test
    void should_update_team_name_after_admin_check() {
        TeamNameUpdateRequest request = new TeamNameUpdateRequest();
        request.setName("Renamed Team");

        BaseResponse response = projectUpdateManager.updateProjectName(TEAM_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectUpdateService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(projectUpdateService).updateProjectName(TEAM_ID, "Renamed Team");
        verifyNoInteractions(workspaceTierValidator);
    }

    @Test
    void should_throw_exception_when_updating_team_name_without_team_admin_access() {
        TeamNameUpdateRequest request = new TeamNameUpdateRequest();
        request.setName("Renamed Team");
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> projectUpdateManager.updateProjectName(TEAM_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectUpdateService);
    }
}

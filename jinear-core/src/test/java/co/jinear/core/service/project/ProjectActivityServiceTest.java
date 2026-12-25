package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ProjectActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private ProjectActivityService projectActivityService;

    @BeforeEach
    void setUp() {
        projectActivityService = new ProjectActivityService(workspaceActivityService);
    }

    @Test
    void should_create_project_initialized_activity_with_name_as_new_state() {
        ProjectDto projectDto = buildProject(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectStateType.ACTIVE);

        projectActivityService.initializeProjectInitializedActivity(PERFORMED_BY, SESSION_ID, projectDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_INITIALIZED, null, "Design Ops");
    }

    @Test
    void should_create_project_task_visibility_type_changed_activity_when_type_is_different() {
        ProjectDto projectDtoBeforeUpdate = buildProject(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectStateType.ACTIVE);

        projectActivityService.initializeProjectTaskVisibilityTypeChangedActivity(PERFORMED_BY, SESSION_ID, projectDtoBeforeUpdate, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_TASK_VISIBILITY_TYPE_CHANGED, "VISIBLE_TO_ALL_PROJECT_MEMBERS", "OWNER_ASSIGNEE_AND_ADMINS");
    }

    @Test
    void should_not_create_activity_when_task_visibility_type_is_the_same() {
        ProjectDto projectDtoBeforeUpdate = buildProject(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectStateType.ACTIVE);

        projectActivityService.initializeProjectTaskVisibilityTypeChangedActivity(PERFORMED_BY, SESSION_ID, projectDtoBeforeUpdate, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_project_state_changed_activity_when_state_is_different() {
        ProjectDto projectDtoBeforeUpdate = buildProject(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectStateType.ACTIVE);

        projectActivityService.initializeProjectStateChangedActivity(PERFORMED_BY, SESSION_ID, projectDtoBeforeUpdate, ProjectStateType.ARCHIVED);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_STATE_CHANGED, "ACTIVE", "ARCHIVED");
    }

    @Test
    void should_not_create_activity_when_project_state_is_the_same() {
        ProjectDto projectDtoBeforeUpdate = buildProject(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectStateType.ARCHIVED);

        projectActivityService.initializeProjectStateChangedActivity(PERFORMED_BY, SESSION_ID, projectDtoBeforeUpdate, ProjectStateType.ARCHIVED);

        verifyNoInteractions(workspaceActivityService);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertProjectActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private ProjectDto buildProject(ProjectTaskVisibilityType taskVisibility, ProjectStateType projectState) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        projectDto.setName("Design Ops");
        projectDto.setTaskVisibility(taskVisibility);
        projectDto.setProjectState(projectState);
        return projectDto;
    }
}

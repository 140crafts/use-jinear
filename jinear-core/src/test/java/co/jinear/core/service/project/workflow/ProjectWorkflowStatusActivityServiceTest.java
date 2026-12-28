package co.jinear.core.service.project.workflow;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ProjectWorkflowStatusActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String STATUS_ID = "status-1";
    private static final String OLD_ICON_COLOR = "2863d9";
    private static final String NEW_ICON_COLOR = "37b24d";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private ProjectWorkflowStatusActivityService projectWorkflowStatusActivityService;

    @BeforeEach
    void setUp() {
        projectWorkflowStatusActivityService = new ProjectWorkflowStatusActivityService(workspaceActivityService);
    }

    @Test
    void should_create_status_initialized_activity_with_name_as_new_state() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus("QA", null, null);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusInitializedActivity(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertStatusActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED, null, "QA");
    }

    @Test
    void should_create_status_name_changed_activity_with_old_and_new_name() {
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = buildStatus("In Review", null, null);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus("Code Review", null, null);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusNameChangedActivity(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertStatusActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_NAME_CHANGED, "In Review", "Code Review");
    }

    @Test
    void should_not_create_status_name_changed_activity_when_name_is_the_same() {
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = buildStatus("In Review", null, null);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus("In Review", null, null);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusNameChangedActivity(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_status_icon_changed_activity_when_only_icon_is_different() {
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = buildStatus("In Review", AppIconEnumType.CIRCLE, OLD_ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus("In Review", AppIconEnumType.ROCKET, OLD_ICON_COLOR);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusIconAndIconColorChangedActivities(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertStatusActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_CHANGED, "CIRCLE", "ROCKET");
    }

    @Test
    void should_create_status_icon_color_changed_activity_when_only_icon_color_is_different() {
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = buildStatus("In Review", AppIconEnumType.ROCKET, OLD_ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus("In Review", AppIconEnumType.ROCKET, NEW_ICON_COLOR);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusIconAndIconColorChangedActivities(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertStatusActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED, OLD_ICON_COLOR, NEW_ICON_COLOR);
    }

    @Test
    void should_create_icon_and_icon_color_changed_activities_without_new_state_when_both_are_cleared() {
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = buildStatus("In Review", AppIconEnumType.ROCKET, OLD_ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus("In Review", null, null);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusIconAndIconColorChangedActivities(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);

        verify(workspaceActivityService, times(2)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = workspaceActivityCreateVoCaptor.getAllValues();
        assertStatusActivity(workspaceActivityCreateVos.get(0), WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_CHANGED, "ROCKET", null);
        assertStatusActivity(workspaceActivityCreateVos.get(1), WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED, OLD_ICON_COLOR, null);
    }

    @Test
    void should_not_create_activity_when_icon_and_icon_color_are_the_same() {
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = buildStatus("In Review", AppIconEnumType.ROCKET, OLD_ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus("In Review", AppIconEnumType.ROCKET, OLD_ICON_COLOR);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusIconAndIconColorChangedActivities(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_order_changed_activity_about_the_project_with_state_group_as_new_state() {
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusOrderChangedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ORDER_CHANGED);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isNull();
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo("STARTED");
    }

    @Test
    void should_create_order_changed_activity_without_new_state_when_state_group_is_null() {
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusOrderChangedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, PROJECT_ID, null);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ORDER_CHANGED);
        assertThat(workspaceActivityCreateVo.getNewState()).isNull();
    }

    @Test
    void should_create_status_removed_activity_with_name_as_old_state() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus("In Review", null, null);

        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusRemovedActivity(PERFORMED_BY, SESSION_ID, projectWorkflowStatusDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertStatusActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_REMOVED, "In Review", null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertStatusActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(STATUS_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private ProjectWorkflowStatusDto buildStatus(String name, AppIconEnumType icon, String iconColor) {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        projectWorkflowStatusDto.setProjectWorkflowStatusId(STATUS_ID);
        projectWorkflowStatusDto.setWorkspaceId(WORKSPACE_ID);
        projectWorkflowStatusDto.setProjectId(PROJECT_ID);
        projectWorkflowStatusDto.setName(name);
        projectWorkflowStatusDto.setIcon(icon);
        projectWorkflowStatusDto.setIconColor(iconColor);
        return projectWorkflowStatusDto;
    }
}

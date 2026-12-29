package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ProjectActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final AppIconEnumType ICON = AppIconEnumType.values()[0];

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

    @Test
    void should_create_icon_and_icon_color_changed_activities_when_both_are_different() {
        ProjectDto projectDtoBeforeChange = buildProjectWithIcon(null, null);
        ProjectDto projectDtoAfterChange = buildProjectWithIcon(ICON, "ff8800");

        projectActivityService.initializeProjectIconAndIconColorChangedActivities(PERFORMED_BY, SESSION_ID, projectDtoBeforeChange, projectDtoAfterChange);

        verify(workspaceActivityService, times(2)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> activities = workspaceActivityCreateVoCaptor.getAllValues();
        assertProjectActivity(activities.get(0), WorkspaceActivityType.PROJECT_ICON_CHANGED, null, ICON.name());
        assertProjectActivity(activities.get(1), WorkspaceActivityType.PROJECT_ICON_COLOR_CHANGED, null, "ff8800");
    }

    @Test
    void should_create_only_icon_color_changed_activity_when_icon_is_the_same() {
        ProjectDto projectDtoBeforeChange = buildProjectWithIcon(ICON, "ff8800");
        ProjectDto projectDtoAfterChange = buildProjectWithIcon(ICON, "0088ff");

        projectActivityService.initializeProjectIconAndIconColorChangedActivities(PERFORMED_BY, SESSION_ID, projectDtoBeforeChange, projectDtoAfterChange);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_ICON_COLOR_CHANGED, "ff8800", "0088ff");
    }

    @Test
    void should_create_profile_picture_changed_activity_with_media_ids() {
        ProjectDto projectDto = buildProjectWithIcon(null, null);

        projectActivityService.initializeProjectProfilePictureChangedActivity(PERFORMED_BY, SESSION_ID, projectDto, buildMedia("media-1"), buildMedia("media-2"));

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_PROFILE_PICTURE_CHANGED, "media-1", "media-2");
    }

    @Test
    void should_not_create_activity_when_project_had_and_has_no_profile_picture() {
        ProjectDto projectDto = buildProjectWithIcon(null, null);

        projectActivityService.initializeProjectProfilePictureChangedActivity(PERFORMED_BY, SESSION_ID, projectDto, null, null);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_activity_with_media_ids_when_cover_image_changes() {
        ProjectDto projectDto = buildProjectWithIcon(null, null);

        projectActivityService.initializeProjectCoverImageChangedActivity(PERFORMED_BY, SESSION_ID, projectDto, buildMedia("media-1"), buildMedia("media-2"));

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectActivity(workspaceActivityCreateVo, WorkspaceActivityType.PROJECT_COVER_IMAGE_CHANGED, "media-1", "media-2");
    }

    @Test
    void should_not_create_activity_when_project_had_and_has_no_cover_image() {
        ProjectDto projectDto = buildProjectWithIcon(null, null);

        projectActivityService.initializeProjectCoverImageChangedActivity(PERFORMED_BY, SESSION_ID, projectDto, null, null);

        verifyNoInteractions(workspaceActivityService);
    }

    private AccessibleMediaDto buildMedia(String mediaId) {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setMediaId(mediaId);
        return accessibleMediaDto;
    }

    private ProjectDto buildProjectWithIcon(AppIconEnumType icon, String iconColor) {
        ProjectDto projectDto = buildProject(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectStateType.ACTIVE);
        projectDto.setIcon(icon);
        projectDto.setIconColor(iconColor);
        return projectDto;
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

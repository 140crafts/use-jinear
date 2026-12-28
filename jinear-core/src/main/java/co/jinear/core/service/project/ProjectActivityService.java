package co.jinear.core.service.project;

import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeProjectInitializedActivity(String performedBy, String performedBySessionId, ProjectDto projectDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDto);
        vo.setType(WorkspaceActivityType.PROJECT_INITIALIZED);
        vo.setNewState(projectDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectTaskVisibilityTypeChangedActivity(String performedBy, String performedBySessionId, ProjectDto projectDtoBeforeUpdate, ProjectTaskVisibilityType taskVisibilityTypeAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDtoBeforeUpdate);
        vo.setType(WorkspaceActivityType.PROJECT_TASK_VISIBILITY_TYPE_CHANGED);
        Optional.of(projectDtoBeforeUpdate).map(ProjectDto::getTaskVisibility).map(ProjectTaskVisibilityType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(taskVisibilityTypeAfterUpdate).map(ProjectTaskVisibilityType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeProjectStateChangedActivity(String performedBy, String performedBySessionId, ProjectDto projectDtoBeforeUpdate, ProjectStateType projectStateAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDtoBeforeUpdate);
        vo.setType(WorkspaceActivityType.PROJECT_STATE_CHANGED);
        Optional.of(projectDtoBeforeUpdate).map(ProjectDto::getProjectState).map(ProjectStateType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(projectStateAfterUpdate).map(ProjectStateType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeProjectIconAndIconColorChangedActivities(String performedBy, String performedBySessionId, ProjectDto projectDtoBeforeChange, ProjectDto projectDtoAfterChange) {
        initializeProjectIconChangedActivity(performedBy, performedBySessionId, projectDtoBeforeChange, projectDtoAfterChange);
        initializeProjectIconColorChangedActivity(performedBy, performedBySessionId, projectDtoBeforeChange, projectDtoAfterChange);
    }

    public void initializeProjectProfilePictureChangedActivity(String performedBy, String performedBySessionId, ProjectDto projectDto, AccessibleMediaDto profilePictureBeforeChange, AccessibleMediaDto profilePictureAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDto);
        vo.setType(WorkspaceActivityType.PROJECT_PROFILE_PICTURE_CHANGED);
        Optional.ofNullable(profilePictureBeforeChange).map(AccessibleMediaDto::getMediaId).ifPresent(vo::setOldState);
        Optional.ofNullable(profilePictureAfterChange).map(AccessibleMediaDto::getMediaId).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeProjectCoverImageChangedActivity(String performedBy, String performedBySessionId, ProjectDto projectDto, AccessibleMediaDto coverImageBeforeChange, AccessibleMediaDto coverImageAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDto);
        vo.setType(WorkspaceActivityType.PROJECT_COVER_IMAGE_CHANGED);
        Optional.ofNullable(coverImageBeforeChange).map(AccessibleMediaDto::getMediaId).ifPresent(vo::setOldState);
        Optional.ofNullable(coverImageAfterChange).map(AccessibleMediaDto::getMediaId).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeProjectIconChangedActivity(String performedBy, String performedBySessionId, ProjectDto projectDtoBeforeChange, ProjectDto projectDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_ICON_CHANGED);
        Optional.of(projectDtoBeforeChange).map(ProjectDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setOldState);
        Optional.of(projectDtoAfterChange).map(ProjectDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeProjectIconColorChangedActivity(String performedBy, String performedBySessionId, ProjectDto projectDtoBeforeChange, ProjectDto projectDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_ICON_COLOR_CHANGED);
        vo.setOldState(projectDtoBeforeChange.getIconColor());
        vo.setNewState(projectDtoAfterChange.getIconColor());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, ProjectDto projectDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(projectDto.getWorkspaceId())
                .projectId(projectDto.getProjectId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(projectDto.getProjectId())
                .build();
    }
}

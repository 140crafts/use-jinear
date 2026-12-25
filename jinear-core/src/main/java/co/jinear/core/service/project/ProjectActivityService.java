package co.jinear.core.service.project;

import co.jinear.core.model.dto.project.ProjectDto;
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

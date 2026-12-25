package co.jinear.core.service.project.workflow;

import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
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
public class ProjectWorkflowStatusActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeProjectWorkflowStatusInitializedActivity(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectWorkflowStatusDto);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED);
        vo.setNewState(projectWorkflowStatusDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectWorkflowStatusNameChangedActivity(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange, ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_NAME_CHANGED);
        vo.setOldState(projectWorkflowStatusDtoBeforeChange.getName());
        vo.setNewState(projectWorkflowStatusDtoAfterChange.getName());
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeProjectWorkflowStatusIconAndIconColorChangedActivities(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange, ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange) {
        initializeProjectWorkflowStatusIconChangedActivity(performedBy, performedBySessionId, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);
        initializeProjectWorkflowStatusIconColorChangedActivity(performedBy, performedBySessionId, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);
    }

    public void initializeProjectWorkflowStatusOrderChangedActivity(String performedBy, String performedBySessionId, String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(workspaceId)
                .projectId(projectId)
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(projectId)
                .type(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ORDER_CHANGED)
                .build();
        Optional.ofNullable(workflowStateGroup).map(ProjectWorkflowStateGroup::name).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectWorkflowStatusRemovedActivity(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectWorkflowStatusDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_REMOVED);
        vo.setOldState(projectWorkflowStatusDtoBeforeRemove.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeProjectWorkflowStatusIconChangedActivity(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange, ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_CHANGED);
        Optional.of(projectWorkflowStatusDtoBeforeChange).map(ProjectWorkflowStatusDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setOldState);
        Optional.of(projectWorkflowStatusDtoAfterChange).map(ProjectWorkflowStatusDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeProjectWorkflowStatusIconColorChangedActivity(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange, ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED);
        vo.setOldState(projectWorkflowStatusDtoBeforeChange.getIconColor());
        vo.setNewState(projectWorkflowStatusDtoAfterChange.getIconColor());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, ProjectWorkflowStatusDto projectWorkflowStatusDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(projectWorkflowStatusDto.getWorkspaceId())
                .projectId(projectWorkflowStatusDto.getProjectId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(projectWorkflowStatusDto.getProjectWorkflowStatusId())
                .build();
    }
}

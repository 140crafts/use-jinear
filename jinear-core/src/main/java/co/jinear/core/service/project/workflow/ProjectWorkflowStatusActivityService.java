package co.jinear.core.service.project.workflow;

import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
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

    public void initializeProjectWorkflowStatusInitializedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDto);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED);
        vo.setNewState(teamWorkflowStatusDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectWorkflowStatusNameChangedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_NAME_CHANGED);
        vo.setOldState(teamWorkflowStatusDtoBeforeChange.getName());
        vo.setNewState(teamWorkflowStatusDtoAfterChange.getName());
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeProjectWorkflowStatusIconAndIconColorChangedActivities(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        initializeProjectWorkflowStatusIconChangedActivity(performedBy, performedBySessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
        initializeProjectWorkflowStatusIconColorChangedActivity(performedBy, performedBySessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
    }

    public void initializeProjectWorkflowStatusOrderChangedActivity(String performedBy, String performedBySessionId, String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(workspaceId)
                .teamId(teamId)
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(teamId)
                .type(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ORDER_CHANGED)
                .build();
        Optional.ofNullable(workflowStateGroup).map(ProjectWorkflowStateGroup::name).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectWorkflowStatusRemovedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_REMOVED);
        vo.setOldState(teamWorkflowStatusDtoBeforeRemove.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeProjectWorkflowStatusIconChangedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_CHANGED);
        Optional.of(teamWorkflowStatusDtoBeforeChange).map(TeamWorkflowStatusDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setOldState);
        Optional.of(teamWorkflowStatusDtoAfterChange).map(TeamWorkflowStatusDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeProjectWorkflowStatusIconColorChangedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED);
        vo.setOldState(teamWorkflowStatusDtoBeforeChange.getIconColor());
        vo.setNewState(teamWorkflowStatusDtoAfterChange.getIconColor());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(teamWorkflowStatusDto.getWorkspaceId())
                .teamId(teamWorkflowStatusDto.getTeamId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(teamWorkflowStatusDto.getTeamWorkflowStatusId())
                .build();
    }
}

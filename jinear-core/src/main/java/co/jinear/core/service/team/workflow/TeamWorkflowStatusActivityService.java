package co.jinear.core.service.team.workflow;

import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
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
public class TeamWorkflowStatusActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeTeamWorkflowStatusInitializedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDto);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED);
        vo.setNewState(teamWorkflowStatusDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTeamWorkflowStatusNameChangedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_NAME_CHANGED);
        vo.setOldState(teamWorkflowStatusDtoBeforeChange.getName());
        vo.setNewState(teamWorkflowStatusDtoAfterChange.getName());
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeTeamWorkflowStatusIconAndIconColorChangedActivities(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        initializeTeamWorkflowStatusIconChangedActivity(performedBy, performedBySessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
        initializeTeamWorkflowStatusIconColorChangedActivity(performedBy, performedBySessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
    }

    public void initializeTeamWorkflowStatusOrderChangedActivity(String performedBy, String performedBySessionId, String workspaceId, String teamId, TeamWorkflowStateGroup workflowStateGroup) {
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(workspaceId)
                .teamId(teamId)
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(teamId)
                .type(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ORDER_CHANGED)
                .build();
        Optional.ofNullable(workflowStateGroup).map(TeamWorkflowStateGroup::name).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTeamWorkflowStatusRemovedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_REMOVED);
        vo.setOldState(teamWorkflowStatusDtoBeforeRemove.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeTeamWorkflowStatusIconChangedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamWorkflowStatusDtoAfterChange);
        vo.setType(WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_CHANGED);
        Optional.of(teamWorkflowStatusDtoBeforeChange).map(TeamWorkflowStatusDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setOldState);
        Optional.of(teamWorkflowStatusDtoAfterChange).map(TeamWorkflowStatusDto::getIcon).map(AppIconEnumType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeTeamWorkflowStatusIconColorChangedActivity(String performedBy, String performedBySessionId, TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange, TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange) {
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

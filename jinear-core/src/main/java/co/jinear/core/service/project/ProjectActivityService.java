package co.jinear.core.service.project;

import co.jinear.core.model.dto.team.TeamDto;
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

    public void initializeProjectInitializedActivity(String performedBy, String performedBySessionId, TeamDto teamDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamDto);
        vo.setType(WorkspaceActivityType.PROJECT_INITIALIZED);
        vo.setNewState(teamDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectTaskVisibilityTypeChangedActivity(String performedBy, String performedBySessionId, TeamDto teamDtoBeforeUpdate, ProjectTaskVisibilityType taskVisibilityTypeAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamDtoBeforeUpdate);
        vo.setType(WorkspaceActivityType.PROJECT_TASK_VISIBILITY_TYPE_CHANGED);
        Optional.of(teamDtoBeforeUpdate).map(TeamDto::getTaskVisibility).map(ProjectTaskVisibilityType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(taskVisibilityTypeAfterUpdate).map(ProjectTaskVisibilityType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeProjectStateChangedActivity(String performedBy, String performedBySessionId, TeamDto teamDtoBeforeUpdate, ProjectStateType teamStateAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamDtoBeforeUpdate);
        vo.setType(WorkspaceActivityType.PROJECT_STATE_CHANGED);
        Optional.of(teamDtoBeforeUpdate).map(TeamDto::getTeamState).map(ProjectStateType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(teamStateAfterUpdate).map(ProjectStateType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, TeamDto teamDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(teamDto.getWorkspaceId())
                .teamId(teamDto.getTeamId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(teamDto.getTeamId())
                .build();
    }
}

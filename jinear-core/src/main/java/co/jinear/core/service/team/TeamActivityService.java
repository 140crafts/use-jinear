package co.jinear.core.service.team;

import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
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
public class TeamActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeTeamInitializedActivity(String performedBy, String performedBySessionId, TeamDto teamDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamDto);
        vo.setType(WorkspaceActivityType.PROJECT_INITIALIZED);
        vo.setNewState(teamDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTeamTaskVisibilityTypeChangedActivity(String performedBy, String performedBySessionId, TeamDto teamDtoBeforeUpdate, TeamTaskVisibilityType taskVisibilityTypeAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamDtoBeforeUpdate);
        vo.setType(WorkspaceActivityType.PROJECT_TASK_VISIBILITY_TYPE_CHANGED);
        Optional.of(teamDtoBeforeUpdate).map(TeamDto::getTaskVisibility).map(TeamTaskVisibilityType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(taskVisibilityTypeAfterUpdate).map(TeamTaskVisibilityType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeTeamStateChangedActivity(String performedBy, String performedBySessionId, TeamDto teamDtoBeforeUpdate, TeamStateType teamStateAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamDtoBeforeUpdate);
        vo.setType(WorkspaceActivityType.PROJECT_STATE_CHANGED);
        Optional.of(teamDtoBeforeUpdate).map(TeamDto::getTeamState).map(TeamStateType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(teamStateAfterUpdate).map(TeamStateType::name).ifPresent(vo::setNewState);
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

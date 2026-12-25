package co.jinear.core.manager.team;

import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.request.team.TeamNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamActivityService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.TeamUpdateService;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeamUpdateManager {

    private final SessionInfoService sessionInfoService;
    private final TeamAccessValidator teamAccessValidator;
    private final WorkspaceTierValidator workspaceTierValidator;
    private final TeamUpdateService teamUpdateService;
    private final TeamRetrieveService teamRetrieveService;
    private final TeamActivityService teamActivityService;

    public BaseResponse updateTeamTaskVisibilityType(String teamId, TeamTaskVisibilityType taskVisibilityType) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        workspaceTierValidator.validateTeamsWorkspaceHasAdvancedTeamTaskVisibilityTypesAccess(teamId);
        log.info("Update team task visibility type has started. currentAccountId: {}", currentAccountId);
        TeamDto teamDtoBeforeUpdate = teamRetrieveService.retrieveTeam(teamId);
        teamUpdateService.updateTeamTaskVisibilityType(teamId, taskVisibilityType);
        teamActivityService.initializeTeamTaskVisibilityTypeChangedActivity(currentAccountId, currentAccountSessionId, teamDtoBeforeUpdate, taskVisibilityType);
        return new BaseResponse();
    }

    public BaseResponse updateTeamName(String teamId, TeamNameUpdateRequest teamNameUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        log.info("Update team name has started. currentAccountId: {}, teamId: {}", currentAccountId, teamId);
        teamUpdateService.updateTeamName(teamId, teamNameUpdateRequest.getName());
        return new BaseResponse();
    }

    public BaseResponse updateTeamState(String teamId, TeamStateType teamState) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        log.info("Update team task visibility type has started. currentAccountId: {}", currentAccountId);
        TeamDto teamDtoBeforeUpdate = teamRetrieveService.retrieveTeam(teamId);
        teamUpdateService.updateTeamState(teamId, teamState);
        teamActivityService.initializeTeamStateChangedActivity(currentAccountId, currentAccountSessionId, teamDtoBeforeUpdate, teamState);
        return new BaseResponse();
    }
}

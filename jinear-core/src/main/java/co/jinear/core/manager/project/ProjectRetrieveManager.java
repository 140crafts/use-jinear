package co.jinear.core.manager.project;

import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectRetrieveManager {

    private final SessionInfoService sessionInfoService;
    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceValidator workspaceValidator;

    public TeamListingResponse retrieveWorkspaceProjects(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("List workspace projects has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<TeamDto> teamDtoList = projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(currentAccountId, workspaceId);
        log.info("List workspace projects has finished.");
        return mapResponse(teamDtoList);
    }

    private TeamListingResponse mapResponse(List<TeamDto> teamDtoList) {
        TeamListingResponse teamListingResponse = new TeamListingResponse();
        teamListingResponse.setTeamDtoList(teamDtoList);
        return teamListingResponse;
    }
}

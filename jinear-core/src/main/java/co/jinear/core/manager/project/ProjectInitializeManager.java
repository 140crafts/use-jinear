package co.jinear.core.manager.project;

import co.jinear.core.converter.project.ProjectInitializeVoConverter;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.response.team.TeamResponse;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectInitializeService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectInitializeManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final WorkspaceTierValidator workspaceTierValidator;
    private final ProjectInitializeService projectInitializeService;
    private final ProjectInitializeVoConverter projectInitializeVoConverter;
    private final ProjectActivityService projectActivityService;

    public TeamResponse initializeProject(TeamInitializeRequest teamInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        String workspaceId = teamInitializeRequest.getWorkspaceId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        validateProjectVisibilityTypeAccess(teamInitializeRequest, workspaceId);
        log.info("Initialize project has started. currentAccountId: {}", currentAccountId);
        ProjectInitializeVo projectInitializeVo = projectInitializeVoConverter.map(teamInitializeRequest, currentAccountId);
        TeamDto teamDto = projectInitializeService.initializeProject(projectInitializeVo);
        projectActivityService.initializeProjectInitializedActivity(currentAccountId, currentAccountSessionId, teamDto);
        log.info("Initialize project has finished.");
        return mapResponse(teamDto);
    }

    private void validateProjectVisibilityTypeAccess(TeamInitializeRequest teamInitializeRequest, String workspaceId) {
        ProjectTaskVisibilityType taskVisibility = teamInitializeRequest.getTaskVisibility();
        if (OWNER_ASSIGNEE_AND_ADMINS.equals(taskVisibility)) {
            workspaceTierValidator.validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(workspaceId);
        }
    }

    private TeamResponse mapResponse(TeamDto teamDto) {
        TeamResponse teamResponse = new TeamResponse();
        teamResponse.setTeamDto(teamDto);
        return teamResponse;
    }
}

package co.jinear.core.manager.project;

import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.team.TeamNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectUpdateService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectUpdateManager {

    private final SessionInfoService sessionInfoService;
    private final ProjectAccessValidator projectAccessValidator;
    private final WorkspaceTierValidator workspaceTierValidator;
    private final ProjectUpdateService projectUpdateService;
    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectActivityService projectActivityService;

    public BaseResponse updateProjectTaskVisibilityType(String teamId, ProjectTaskVisibilityType taskVisibilityType) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        workspaceTierValidator.validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(teamId);
        log.info("Update project task visibility type has started. currentAccountId: {}", currentAccountId);
        TeamDto teamDtoBeforeUpdate = projectRetrieveService.retrieveProject(teamId);
        projectUpdateService.updateProjectTaskVisibilityType(teamId, taskVisibilityType);
        projectActivityService.initializeProjectTaskVisibilityTypeChangedActivity(currentAccountId, currentAccountSessionId, teamDtoBeforeUpdate, taskVisibilityType);
        return new BaseResponse();
    }

    public BaseResponse updateProjectName(String teamId, TeamNameUpdateRequest teamNameUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        log.info("Update project name has started. currentAccountId: {}, teamId: {}", currentAccountId, teamId);
        projectUpdateService.updateProjectName(teamId, teamNameUpdateRequest.getName());
        return new BaseResponse();
    }

    public BaseResponse updateProjectState(String teamId, ProjectStateType teamState) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        log.info("Update project task visibility type has started. currentAccountId: {}", currentAccountId);
        TeamDto teamDtoBeforeUpdate = projectRetrieveService.retrieveProject(teamId);
        projectUpdateService.updateProjectState(teamId, teamState);
        projectActivityService.initializeProjectStateChangedActivity(currentAccountId, currentAccountSessionId, teamDtoBeforeUpdate, teamState);
        return new BaseResponse();
    }
}

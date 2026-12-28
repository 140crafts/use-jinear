package co.jinear.core.manager.project;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.project.ProjectIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectUpdateService;
import co.jinear.core.validator.common.ColorValidator;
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
    private final ColorValidator colorValidator;

    public BaseResponse updateProjectTaskVisibilityType(String projectId, ProjectTaskVisibilityType taskVisibilityType) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        workspaceTierValidator.validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(projectId);
        log.info("Update project task visibility type has started. currentAccountId: {}", currentAccountId);
        ProjectDto projectDtoBeforeUpdate = projectRetrieveService.retrieveProject(projectId);
        projectUpdateService.updateProjectTaskVisibilityType(projectId, taskVisibilityType);
        projectActivityService.initializeProjectTaskVisibilityTypeChangedActivity(currentAccountId, currentAccountSessionId, projectDtoBeforeUpdate, taskVisibilityType);
        return new BaseResponse();
    }

    public BaseResponse updateProjectName(String projectId, ProjectNameUpdateRequest projectNameUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        log.info("Update project name has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        projectUpdateService.updateProjectName(projectId, projectNameUpdateRequest.getName());
        return new BaseResponse();
    }

    public BaseResponse changeProjectIconAndIconColor(String projectId, ProjectIconAndIconColorChangeRequest projectIconAndIconColorChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        colorValidator.validateHexColorIfPresent(projectIconAndIconColorChangeRequest.getIconColor());
        log.info("Change project icon and icon color has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        ProjectDto projectDtoBeforeChange = projectRetrieveService.retrieveProject(projectId);
        ProjectDto projectDtoAfterChange = projectUpdateService.changeProjectIconAndIconColor(projectId, projectIconAndIconColorChangeRequest.getIcon(), projectIconAndIconColorChangeRequest.getIconColor());
        projectActivityService.initializeProjectIconAndIconColorChangedActivities(currentAccountId, currentAccountSessionId, projectDtoBeforeChange, projectDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse updateProjectState(String projectId, ProjectStateType projectState) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        log.info("Update project task visibility type has started. currentAccountId: {}", currentAccountId);
        ProjectDto projectDtoBeforeUpdate = projectRetrieveService.retrieveProject(projectId);
        projectUpdateService.updateProjectState(projectId, projectState);
        projectActivityService.initializeProjectStateChangedActivity(currentAccountId, currentAccountSessionId, projectDtoBeforeUpdate, projectState);
        return new BaseResponse();
    }
}

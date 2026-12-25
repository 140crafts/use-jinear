package co.jinear.core.manager.project;

import co.jinear.core.converter.project.ProjectInitializeVoConverter;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.response.project.ProjectResponse;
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

    public ProjectResponse initializeProject(ProjectInitializeRequest projectInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        String workspaceId = projectInitializeRequest.getWorkspaceId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        validateProjectVisibilityTypeAccess(projectInitializeRequest, workspaceId);
        log.info("Initialize project has started. currentAccountId: {}", currentAccountId);
        ProjectInitializeVo projectInitializeVo = projectInitializeVoConverter.map(projectInitializeRequest, currentAccountId);
        ProjectDto projectDto = projectInitializeService.initializeProject(projectInitializeVo);
        projectActivityService.initializeProjectInitializedActivity(currentAccountId, currentAccountSessionId, projectDto);
        log.info("Initialize project has finished.");
        return mapResponse(projectDto);
    }

    private void validateProjectVisibilityTypeAccess(ProjectInitializeRequest projectInitializeRequest, String workspaceId) {
        ProjectTaskVisibilityType taskVisibility = projectInitializeRequest.getTaskVisibility();
        if (OWNER_ASSIGNEE_AND_ADMINS.equals(taskVisibility)) {
            workspaceTierValidator.validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(workspaceId);
        }
    }

    private ProjectResponse mapResponse(ProjectDto projectDto) {
        ProjectResponse projectResponse = new ProjectResponse();
        projectResponse.setProjectDto(projectDto);
        return projectResponse;
    }
}

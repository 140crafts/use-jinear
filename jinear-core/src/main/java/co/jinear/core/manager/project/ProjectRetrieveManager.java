package co.jinear.core.manager.project;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.response.project.ProjectListingResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectMediaService;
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
    private final ProjectMediaService projectMediaService;

    public ProjectListingResponse retrieveWorkspaceProjects(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("List workspace projects has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<ProjectDto> projectDtoList = projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(currentAccountId, workspaceId);
        projectMediaService.fillProfilePicturesAndCoverImages(projectDtoList);
        log.info("List workspace projects has finished.");
        return mapResponse(projectDtoList);
    }

    private ProjectListingResponse mapResponse(List<ProjectDto> projectDtoList) {
        ProjectListingResponse projectListingResponse = new ProjectListingResponse();
        projectListingResponse.setProjectDtoList(projectDtoList);
        return projectListingResponse;
    }
}

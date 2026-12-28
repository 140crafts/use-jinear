package co.jinear.core.validator.project;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectValidator {

    private final ProjectRetrieveService projectRetrieveService;

    public void validateProjectNameIsNotUsedInWorkspace(String projectName, String workspaceId) {
        log.info("Validating project name is not used in workspace before. projectName: {}, workspaceId: {}", projectName, workspaceId);
        projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(projectName, workspaceId)
                .ifPresent(projectDto -> {
                    throw new BusinessException("workspace.project.project-name-is-taken");
                });
    }

    public void validateProjectTagIsNotUsedInWorkspace(String projectTag, String workspaceId) {
        log.info("Validating project tag is not used in workspace before. projectTag: {}, workspaceId: {}", projectTag, workspaceId);
        projectRetrieveService.retrieveProjectByTagOptional(projectTag, workspaceId)
                .ifPresent(projectDto -> {
                    throw new BusinessException("workspace.project.project-tag-is-taken");
                });
    }

    public void validateProjectUsernameIsNotUsedInWorkspace(String username, String workspaceId) {
        log.info("Validating project username is not used in workspace before. projectUsername: {}, workspaceId: {}", username, workspaceId);
        projectRetrieveService.retrieveProjectByUsernameOptional(username, workspaceId)
                .ifPresent(projectDto -> {
                    throw new BusinessException("workspace.project.project-username-is-taken");
                });
    }

    public void validateAllExistsAndActiveWithinSameWorkspace(String workspaceId, List<String> projectIds) {
        log.info("Validate all exists and active within same workspace has started. workspaceId: {}, projectIds: {}", workspaceId, NormalizeHelper.listToString(projectIds));
        if (Boolean.FALSE.equals(projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(workspaceId, projectIds))) {
            throw new NotFoundException();
        }
    }
}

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

    public void validateProjectNameIsNotUsedInWorkspace(String teamName, String workspaceId) {
        log.info("Validating project name is not used in workspace before. teamName: {}, workspaceId: {}", teamName, workspaceId);
        projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(teamName, workspaceId)
                .ifPresent(teamDto -> {
                    throw new BusinessException("workspace.team.team-name-is-taken");
                });
    }

    public void validateProjectTagIsNotUsedInWorkspace(String teamTag, String workspaceId) {
        log.info("Validating project tag is not used in workspace before. teamTag: {}, workspaceId: {}", teamTag, workspaceId);
        projectRetrieveService.retrieveProjectByTagOptional(teamTag, workspaceId)
                .ifPresent(teamDto -> {
                    throw new BusinessException("workspace.team.team-tag-is-taken");
                });
    }

    public void validateProjectUsernameIsNotUsedInWorkspace(String username, String workspaceId) {
        log.info("Validating project username is not used in workspace before. teamUsername: {}, workspaceId: {}", username, workspaceId);
        projectRetrieveService.retrieveProjectByUsernameOptional(username, workspaceId)
                .ifPresent(teamDto -> {
                    throw new BusinessException("workspace.team.team-username-is-taken");
                });
    }

    public void validateAllExistsAndActiveWithinSameWorkspace(String workspaceId, List<String> teamIds) {
        log.info("Validate all exists and active within same workspace has started. workspaceId: {}, teamIds: {}", workspaceId, NormalizeHelper.listToString(teamIds));
        if (Boolean.FALSE.equals(projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(workspaceId, teamIds))) {
            throw new NotFoundException();
        }
    }
}

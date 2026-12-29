package co.jinear.core.service.project;

import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.system.NumberCompareHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectRetrieveService {

    private final ProjectRepository projectRepository;
    private final WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final ProjectDtoConverter projectDtoConverter;

    public List<ProjectDto> listWorkspaceProjectsByAccountWorkspaceRole(String accountId, String workspaceId) {
        log.info("List workspace projects by account role has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        WorkspaceAccountRoleType workspaceAccountRoleType = workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(accountId, workspaceId);
        log.info("Account's workspace role is: {}", workspaceAccountRoleType);
        if (Arrays.asList(OWNER, ADMIN).contains(workspaceAccountRoleType)) {
            return retrieveWorkspaceProjects(workspaceId);
        } else if (MEMBER.equals(workspaceAccountRoleType)) {
            return retrieveAccountWorkspaceProjects(accountId, workspaceId);
        }
        throw new BusinessException();
    }

    public List<ProjectDto> retrieveWorkspaceProjects(String workspaceId) {
        log.info("Retrieve workspace projects has started. workspaceId: {}", workspaceId);
        return projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(workspaceId).stream()
                .map(projectDtoConverter::map)
                .toList();
    }

    public List<ProjectDto> retrieveAccountWorkspaceProjects(String accountId, String workspaceId) {
        log.info("Retrieve account workspace projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(accountId, workspaceId).stream()
                .map(ProjectMemberDto::getProject)
                .toList();
    }

    public Project retrieveEntity(String projectId) {
        log.info("Retrieve project entity has started. projectId: {}", projectId);
        return projectRepository.findByProjectIdAndPassiveIdIsNull(projectId)
                .orElseThrow(NotFoundException::new);
    }

    public ProjectDto retrieveProject(String projectId) {
        log.info("Retrieve project has started. projectId: {}", projectId);
        return projectRepository.findByProjectIdAndPassiveIdIsNull(projectId)
                .map(projectDtoConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public ProjectDto retrieveActiveProjectByUsername(String projectUsername, String workspaceId) {
        log.info("Retrieve active project by name has started. projectUsername: {}, workspaceId: {}", projectUsername, workspaceId);
        return projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(projectUsername, workspaceId)
                .map(projectDtoConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<ProjectDto> retrieveProjectIncludingPassivesByNameOptional(String projectName, String workspaceId) {
        log.info("Retrieve project including passives by name has started. projectName: {}, workspaceId: {}", projectName, workspaceId);
        return projectRepository.findByNameAndWorkspaceId(projectName, workspaceId)
                .map(projectDtoConverter::map);
    }

    public ProjectDto retrieveProjectByTag(String tag, String workspaceId) {
        log.info("Retrieve project by tag has started. tag: {}, workspaceId: {}", tag, workspaceId);
        return retrieveProjectByTagOptional(tag, workspaceId)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<ProjectDto> retrieveProjectByTagOptional(String tag, String workspaceId) {
        log.info("Retrieve project by tag has started. tag: {}, workspaceId: {}", tag, workspaceId);
        return projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(tag, workspaceId)
                .map(projectDtoConverter::map);
    }

    public Optional<ProjectDto> retrieveProjectByUsernameOptional(String username, String workspaceId) {
        log.info("Retrieve project by username has started. username: {}, workspaceId: {}", username, workspaceId);
        return projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(username, workspaceId)
                .map(projectDtoConverter::map);
    }

    public boolean checkProjectExistenceWithState(String workspaceId, String projectId, ProjectStateType projectStateType) {
        return projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(workspaceId, projectId, projectStateType);
    }

    public boolean checkAllExistsAndActiveWithinSameWorkspace(String workspaceId, List<String> projectIds) {
        Long count = projectRepository.countAllByWorkspaceIdAndProjectIdIsInAndProjectStateAndPassiveIdIsNull(workspaceId, projectIds, ProjectStateType.ACTIVE);
        return NumberCompareHelper.isEquals(Long.valueOf(projectIds.size()), count);
    }

    public SizeBucket approximateActiveProjects() {
        log.info("Approximate active projects has started.");
        return SizeBucket.from(projectRepository.countAllByPassiveIdIsNull());
    }
}

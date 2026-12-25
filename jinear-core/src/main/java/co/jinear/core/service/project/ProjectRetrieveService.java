package co.jinear.core.service.project;

import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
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

    public List<TeamDto> listWorkspaceProjectsByAccountWorkspaceRole(String accountId, String workspaceId) {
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

    public List<TeamDto> retrieveWorkspaceProjects(String workspaceId) {
        log.info("Retrieve workspace projects has started. workspaceId: {}", workspaceId);
        return projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(workspaceId).stream()
                .map(projectDtoConverter::map)
                .toList();
    }

    public List<TeamDto> retrieveAccountWorkspaceProjects(String accountId, String workspaceId) {
        log.info("Retrieve account workspace projects has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        return projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(accountId, workspaceId).stream()
                .map(TeamMemberDto::getTeam)
                .toList();
    }

    public Project retrieveEntity(String teamId) {
        log.info("Retrieve project entity has started. teamId: {}", teamId);
        return projectRepository.findByTeamIdAndPassiveIdIsNull(teamId)
                .orElseThrow(NotFoundException::new);
    }

    public TeamDto retrieveProject(String teamId) {
        log.info("Retrieve project has started. teamId: {}", teamId);
        return projectRepository.findByTeamIdAndPassiveIdIsNull(teamId)
                .map(projectDtoConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public TeamDto retrieveActiveProjectByUsername(String teamUsername, String workspaceId) {
        log.info("Retrieve active project by name has started. teamUsername: {}, workspaceId: {}", teamUsername, workspaceId);
        return projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(teamUsername, workspaceId)
                .map(projectDtoConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<TeamDto> retrieveProjectIncludingPassivesByNameOptional(String teamName, String workspaceId) {
        log.info("Retrieve project including passives by name has started. teamName: {}, workspaceId: {}", teamName, workspaceId);
        return projectRepository.findByNameAndWorkspaceId(teamName, workspaceId)
                .map(projectDtoConverter::map);
    }

    public TeamDto retrieveProjectByTag(String tag, String workspaceId) {
        log.info("Retrieve project by tag has started. tag: {}, workspaceId: {}", tag, workspaceId);
        return retrieveProjectByTagOptional(tag, workspaceId)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<TeamDto> retrieveProjectByTagOptional(String tag, String workspaceId) {
        log.info("Retrieve project by tag has started. tag: {}, workspaceId: {}", tag, workspaceId);
        return projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(tag, workspaceId)
                .map(projectDtoConverter::map);
    }

    public Optional<TeamDto> retrieveProjectByUsernameOptional(String username, String workspaceId) {
        log.info("Retrieve project by username has started. username: {}, workspaceId: {}", username, workspaceId);
        return projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(username, workspaceId)
                .map(projectDtoConverter::map);
    }

    public boolean checkProjectExistenceWithState(String workspaceId, String teamId, ProjectStateType projectStateType) {
        return projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(workspaceId, teamId, projectStateType);
    }

    public boolean checkAllExistsAndActiveWithinSameWorkspace(String workspaceId, List<String> teamIds) {
        Long count = projectRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(workspaceId, teamIds, ProjectStateType.ACTIVE);
        return NumberCompareHelper.isEquals(Long.valueOf(teamIds.size()), count);
    }

    public SizeBucket approximateActiveProjects() {
        log.info("Approximate active projects has started.");
        return SizeBucket.from(projectRepository.countAllByPassiveIdIsNull());
    }
}

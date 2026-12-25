package co.jinear.core.validator.project;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

import static co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType.ADMIN;
import static co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType.OWNER;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectAccessValidator {

    private final WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final ProjectRetrieveService projectRetrieveService;

    public void validateProjectAccess(String accountId, String teamId) {
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        String workspaceId = teamDto.getWorkspaceId();
        validateProjectAccess(accountId, workspaceId, teamId);
    }

    public void validateAllHasProjectAccess(List<String> accountIds, String teamId){
        if (!isAllProjectMember(accountIds, teamId)){
            throw new NoAccessException();
        }
    }

    public void validateProjectMember(String accountId, String teamId) {
        if (!isAccountProjectMember(accountId, teamId)) {
            throw new NoAccessException();
        }
    }

    public void validateProjectAccess(String accountId, TeamDto teamDto) {
        String workspaceId = teamDto.getWorkspaceId();
        validateProjectAccess(accountId, workspaceId, teamDto.getTeamId());
    }

    public void validateProjectAccess(String accountId, String workspaceId, String teamId) {
        if (!isWorkspaceAdminOrOwner(accountId, workspaceId) && !isAccountProjectMember(accountId, teamId)) {
            throw new NoAccessException();
        }
    }

    public boolean checkProjectAccess(String accountId, String workspaceId, String teamId) {
        return isWorkspaceAdminOrOwner(accountId, workspaceId) || isAccountProjectMember(accountId, teamId);
    }

    public boolean checkProjectAdminAccess(String accountId, String workspaceId, String teamId) {
        return isWorkspaceAdminOrOwner(accountId, workspaceId) || isAccountProjectAdmin(accountId, teamId);
    }

    public void validateProjectAdminAccess(String accountId, String teamId) {
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        String workspaceId = teamDto.getWorkspaceId();
        validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, workspaceId, teamId);
    }

    public void validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(String accountId, String workspaceId, String teamId) {
        if (!isWorkspaceAdminOrOwner(accountId, workspaceId) && !isAccountProjectAdmin(accountId, teamId)) {
            throw new NoAccessException();
        }
    }

    private boolean isWorkspaceAdminOrOwner(String accountId, String workspaceId) {
        return workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(accountId, workspaceId)
                .map(Arrays.asList(OWNER, ADMIN)::contains)
                .orElse(Boolean.FALSE);
    }

    public boolean isAccountProjectMember(String accountId, String teamId) {
        return projectMemberRetrieveService.isAccountProjectMember(accountId, teamId);
    }

    public boolean isAllProjectMember(List<String> accountIds, String teamId) {
        return projectMemberRetrieveService.isAllProjectMember(accountIds, teamId);
    }

    public boolean isAccountProjectAdmin(String accountId, String teamId) {
        return projectMemberRetrieveService.isAccountHasRoleInProject(accountId, teamId, ProjectMemberRoleType.ADMIN);
    }
}

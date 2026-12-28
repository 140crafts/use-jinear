package co.jinear.core.validator.project;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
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

    public void validateProjectAccess(String accountId, String projectId) {
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        String workspaceId = projectDto.getWorkspaceId();
        validateProjectAccess(accountId, workspaceId, projectId);
    }

    public void validateAllHasProjectAccess(List<String> accountIds, String projectId){
        if (!isAllProjectMember(accountIds, projectId)){
            throw new NoAccessException();
        }
    }

    public void validateProjectMember(String accountId, String projectId) {
        if (!isAccountProjectMember(accountId, projectId)) {
            throw new NoAccessException();
        }
    }

    public void validateProjectAccess(String accountId, ProjectDto projectDto) {
        String workspaceId = projectDto.getWorkspaceId();
        validateProjectAccess(accountId, workspaceId, projectDto.getProjectId());
    }

    public void validateProjectAccess(String accountId, String workspaceId, String projectId) {
        if (!isWorkspaceAdminOrOwner(accountId, workspaceId) && !isAccountProjectMember(accountId, projectId)) {
            throw new NoAccessException();
        }
    }

    public boolean checkProjectAccess(String accountId, String workspaceId, String projectId) {
        return isWorkspaceAdminOrOwner(accountId, workspaceId) || isAccountProjectMember(accountId, projectId);
    }

    public boolean checkProjectAdminAccess(String accountId, String workspaceId, String projectId) {
        return isWorkspaceAdminOrOwner(accountId, workspaceId) || isAccountProjectAdmin(accountId, projectId);
    }

    public void validateProjectAdminAccess(String accountId, String projectId) {
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        String workspaceId = projectDto.getWorkspaceId();
        validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, workspaceId, projectId);
    }

    public void validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(String accountId, String workspaceId, String projectId) {
        if (!isWorkspaceAdminOrOwner(accountId, workspaceId) && !isAccountProjectAdmin(accountId, projectId)) {
            throw new NoAccessException();
        }
    }

    private boolean isWorkspaceAdminOrOwner(String accountId, String workspaceId) {
        return workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(accountId, workspaceId)
                .map(Arrays.asList(OWNER, ADMIN)::contains)
                .orElse(Boolean.FALSE);
    }

    public boolean isAccountProjectMember(String accountId, String projectId) {
        return projectMemberRetrieveService.isAccountProjectMember(accountId, projectId);
    }

    public boolean isAllProjectMember(List<String> accountIds, String projectId) {
        return projectMemberRetrieveService.isAllProjectMember(accountIds, projectId);
    }

    public boolean isAccountProjectAdmin(String accountId, String projectId) {
        return projectMemberRetrieveService.isAccountHasRoleInProject(accountId, projectId, ProjectMemberRoleType.ADMIN);
    }
}

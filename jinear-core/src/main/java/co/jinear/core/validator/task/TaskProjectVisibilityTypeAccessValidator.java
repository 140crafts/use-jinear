package co.jinear.core.validator.task;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static co.jinear.core.model.enumtype.project.ProjectMemberRoleType.ADMIN;
import static co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskProjectVisibilityTypeAccessValidator {

    public void validateTaskAccess(String currentAccountId, ProjectMemberDto projectMemberDto, String ownerId, String assignedTo) {
        log.info("Validating task access. currentAccountId: {}, ownerId: {}, assignedTo: {}", currentAccountId, ownerId, assignedTo);
        if (!hasTaskAccess(currentAccountId, projectMemberDto, ownerId, assignedTo)) {
            throw new NoAccessException();
        }
    }

    public boolean hasTaskAccess(String currentAccountId, ProjectMemberDto projectMemberDto, String ownerId, String assignedTo) {
        ProjectDto projectDto = projectMemberDto.getProject();
        ProjectTaskVisibilityType taskVisibility = projectDto.getTaskVisibility();
        ProjectMemberRoleType role = projectMemberDto.getRole();
        log.info("Has task access control started. currentAccountId: {}, projectId: {}, taskVisibility: {}, role:{}, ownerId: {}, assignedTo: {}", currentAccountId, projectMemberDto.getProjectId(), role, taskVisibility, ownerId, assignedTo);
        if (OWNER_ASSIGNEE_AND_ADMINS.equals(taskVisibility)) {
            return ADMIN.equals(role) || (currentAccountId.equalsIgnoreCase(ownerId) || currentAccountId.equalsIgnoreCase(assignedTo));
        }
        return Boolean.TRUE;
    }
}

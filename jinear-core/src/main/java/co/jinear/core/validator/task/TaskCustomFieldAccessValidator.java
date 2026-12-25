package co.jinear.core.validator.task;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskCustomFieldAccessValidator {

    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;

    public void validateCanChangeFieldDefinition(String accountId, TaskCustomFieldDto taskCustomFieldDto) {
        validateCanChangeFieldDefinition(accountId, taskCustomFieldDto.getWorkspaceId(), taskCustomFieldDto.getProjectId());
    }

    public void validateCanChangeFieldDefinition(String accountId, String workspaceId, String projectIdOrNullForWorkspaceFields) {
        if (Objects.isNull(projectIdOrNullForWorkspaceFields)) {
            workspaceValidator.validateHasAdminAccess(accountId, workspaceId);
            return;
        }
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(accountId, workspaceId, projectIdOrNullForWorkspaceFields);
    }

    public void validateCanReadField(String accountId, TaskCustomFieldDto taskCustomFieldDto) {
        if (Objects.isNull(taskCustomFieldDto.getProjectId())) {
            workspaceValidator.validateHasAccess(accountId, taskCustomFieldDto.getWorkspaceId());
            return;
        }
        projectAccessValidator.validateProjectAccess(accountId, taskCustomFieldDto.getWorkspaceId(), taskCustomFieldDto.getProjectId());
    }

    public void validateCanAddOption(String accountId, TaskCustomFieldDto taskCustomFieldDto) {
        if (canChangeFieldDefinition(accountId, taskCustomFieldDto)) {
            return;
        }
        if (!Boolean.TRUE.equals(taskCustomFieldDto.getMembersCanAddOptions())) {
            log.info("Members cannot add options to this task custom field. accountId: {}, taskCustomFieldId: {}", accountId, taskCustomFieldDto.getTaskCustomFieldId());
            throw new NoAccessException();
        }
        validateCanReadField(accountId, taskCustomFieldDto);
    }

    private boolean canChangeFieldDefinition(String accountId, TaskCustomFieldDto taskCustomFieldDto) {
        String workspaceId = taskCustomFieldDto.getWorkspaceId();
        String projectIdOrNullForWorkspaceField = taskCustomFieldDto.getProjectId();
        if (Objects.isNull(projectIdOrNullForWorkspaceField)) {
            return workspaceValidator.isWorkspaceAdminOrOwner(accountId, workspaceId);
        }
        return projectAccessValidator.checkProjectAdminAccess(accountId, workspaceId, projectIdOrNullForWorkspaceField);
    }
}

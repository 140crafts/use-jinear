package co.jinear.core.service.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldService {

    private final TaskCustomFieldOperationService taskCustomFieldOperationService;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskCustomFieldLockService taskCustomFieldLockService;

    public TaskCustomFieldDto initializeFieldWithOptions(TaskCustomFieldInitializeVo taskCustomFieldInitializeVo) {
        String workspaceId = taskCustomFieldInitializeVo.getWorkspaceId();
        taskCustomFieldLockService.lockFieldDefinitionsOfWorkspace(workspaceId);
        try {
            return taskCustomFieldOperationService.initializeFieldWithOptions(taskCustomFieldInitializeVo);
        } finally {
            taskCustomFieldLockService.unlockFieldDefinitionsOfWorkspace(workspaceId);
        }
    }

    public TaskCustomFieldDto updateNameAndSettings(TaskCustomFieldUpdateVo taskCustomFieldUpdateVo) {
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldUpdateVo.getTaskCustomFieldId());
        String workspaceId = taskCustomFieldDto.getWorkspaceId();
        taskCustomFieldLockService.lockFieldDefinitionsOfWorkspace(workspaceId);
        try {
            return taskCustomFieldOperationService.updateNameAndSettings(taskCustomFieldUpdateVo);
        } finally {
            taskCustomFieldLockService.unlockFieldDefinitionsOfWorkspace(workspaceId);
        }
    }

    public void removeFieldAndItsValues(String taskCustomFieldId, String performingAccountId) {
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        String workspaceId = taskCustomFieldDto.getWorkspaceId();
        taskCustomFieldLockService.lockFieldDefinitionsOfWorkspace(workspaceId);
        try {
            taskCustomFieldOperationService.removeFieldAndItsValues(taskCustomFieldId, performingAccountId);
        } finally {
            taskCustomFieldLockService.unlockFieldDefinitionsOfWorkspace(workspaceId);
        }
    }

    public void reorderFieldsOfWorkspaceOrProjectScope(String workspaceId, String projectIdOrNullForWorkspaceFields, List<String> orderedTaskCustomFieldIds) {
        taskCustomFieldLockService.lockFieldDefinitionsOfWorkspace(workspaceId);
        try {
            taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrProjectScope(workspaceId, projectIdOrNullForWorkspaceFields, orderedTaskCustomFieldIds);
        } finally {
            taskCustomFieldLockService.unlockFieldDefinitionsOfWorkspace(workspaceId);
        }
    }
}

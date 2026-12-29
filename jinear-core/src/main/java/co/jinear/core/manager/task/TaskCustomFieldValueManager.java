package co.jinear.core.manager.task;

import co.jinear.core.converter.task.customfield.TaskCustomFieldActivityStateConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldActivityStateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldValueService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldValueManager {

    private final SessionInfoService sessionInfoService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskAccessValidator taskAccessValidator;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskCustomFieldValueValidator taskCustomFieldValueValidator;
    private final TaskCustomFieldValueService taskCustomFieldValueService;
    private final TaskCustomFieldVoConverter taskCustomFieldVoConverter;
    private final TaskCustomFieldActivityStateConverter taskCustomFieldActivityStateConverter;
    private final TaskActivityService taskActivityService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    public TaskResponse replaceFieldValuesOfTask(String taskId, String taskCustomFieldId, TaskCustomFieldValueRequest taskCustomFieldValueRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = retrieveTaskAndValidateAccess(currentAccountId, taskId);
        TaskCustomFieldDto taskCustomFieldDto = retrieveFieldAndValidateItIsAvailableInTaskProject(taskCustomFieldId, taskDtoBeforeUpdate);
        TaskCustomFieldValueVo taskCustomFieldValueVo = taskCustomFieldVoConverter.map(taskCustomFieldValueRequest, taskCustomFieldId);
        taskCustomFieldValueValidator.validateValueAgainstFieldTypeAndSettings(taskCustomFieldDto, taskCustomFieldValueVo, taskDtoBeforeUpdate.getProjectId());
        log.info("Update task custom field value has started. currentAccountId: {}, taskId: {}, taskCustomFieldId: {}", currentAccountId, taskId, taskCustomFieldId);
        taskCustomFieldValueService.replaceValuesOfTaskField(taskId, taskCustomFieldValueVo, currentAccountId);
        TaskDto taskDtoAfterUpdate = taskRetrieveService.retrieve(taskId);
        initializeActivityIfValuesChanged(currentAccountId, currentAccountSessionId, taskCustomFieldDto, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDtoAfterUpdate);
    }

    public TaskResponse clearFieldValuesOfTask(String taskId, String taskCustomFieldId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDtoBeforeUpdate = retrieveTaskAndValidateAccess(currentAccountId, taskId);
        TaskCustomFieldDto taskCustomFieldDto = retrieveFieldAndValidateItIsAvailableInTaskProject(taskCustomFieldId, taskDtoBeforeUpdate);
        taskCustomFieldValueValidator.validateFieldIsNotRequiredBeforeClear(taskCustomFieldDto);
        log.info("Clear task custom field value has started. currentAccountId: {}, taskId: {}, taskCustomFieldId: {}", currentAccountId, taskId, taskCustomFieldId);
        taskCustomFieldValueService.clearValuesOfTaskField(taskId, taskCustomFieldId, currentAccountId);
        TaskDto taskDtoAfterUpdate = taskRetrieveService.retrieve(taskId);
        initializeActivityIfValuesChanged(currentAccountId, currentAccountSessionId, taskCustomFieldDto, taskDtoBeforeUpdate, taskDtoAfterUpdate);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, taskDtoAfterUpdate);
    }

    private TaskDto retrieveTaskAndValidateAccess(String currentAccountId, String taskId) {
        TaskDto taskDto = taskRetrieveService.retrieve(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        return taskDto;
    }

    private TaskCustomFieldDto retrieveFieldAndValidateItIsAvailableInTaskProject(String taskCustomFieldId, TaskDto taskDto) {
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldValueValidator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(taskCustomFieldDto, taskDto);
        return taskCustomFieldDto;
    }

    private void initializeActivityIfValuesChanged(String currentAccountId, String currentAccountSessionId, TaskCustomFieldDto taskCustomFieldDto, TaskDto taskDtoBeforeUpdate, TaskDto taskDtoAfterUpdate) {
        TaskCustomFieldActivityStateVo oldState = taskCustomFieldActivityStateConverter.mapStateOfFieldOnTask(taskCustomFieldDto, taskDtoBeforeUpdate);
        TaskCustomFieldActivityStateVo newState = taskCustomFieldActivityStateConverter.mapStateOfFieldOnTask(taskCustomFieldDto, taskDtoAfterUpdate);
        if (oldState.equals(newState)) {
            log.info("Task custom field value did not change, no activity is written. taskCustomFieldId: {}", taskCustomFieldDto.getTaskCustomFieldId());
            return;
        }
        String oldStateJson = taskCustomFieldActivityStateConverter.writeAsJson(oldState);
        String newStateJson = taskCustomFieldActivityStateConverter.writeAsJson(newState);
        taskActivityService.initializeCustomFieldUpdateActivity(currentAccountId, currentAccountSessionId, taskDtoAfterUpdate, taskCustomFieldDto.getTaskCustomFieldId(), taskCustomFieldDto.getName(), oldStateJson, newStateJson);
    }

    private TaskResponse mapResponseWithRelationsHiddenFromAccountMasked(String accountId, TaskDto taskDto) {
        TaskDto taskWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(accountId, taskDto);
        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setTaskDto(taskWithHiddenRelationsMasked);
        return taskResponse;
    }
}

package co.jinear.core.manager.task;

import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldOptionResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldResponse;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldActivityService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOptionRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOptionService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldDefinitionValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;
    private final TaskCustomFieldAccessValidator taskCustomFieldAccessValidator;
    private final TaskCustomFieldDefinitionValidator taskCustomFieldDefinitionValidator;
    private final ProjectRetrieveService projectRetrieveService;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskCustomFieldService taskCustomFieldService;
    private final TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    private final TaskCustomFieldOptionService taskCustomFieldOptionService;
    private final TaskCustomFieldVoConverter taskCustomFieldVoConverter;
    private final TaskCustomFieldActivityService taskCustomFieldActivityService;

    public TaskCustomFieldListingResponse retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(String projectId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        projectAccessValidator.validateProjectAccess(currentAccountId, projectDto);
        log.info("Retrieve task custom fields, workspace and project fields combined, has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        List<TaskCustomFieldDto> workspaceAndProjectFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(projectDto.getWorkspaceId(), projectId);
        return mapResponse(workspaceAndProjectFieldsCombined);
    }

    public TaskCustomFieldListingResponse retrieveCustomFieldsWorkspaceFieldsOnly(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("Retrieve task custom fields, workspace fields only, has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<TaskCustomFieldDto> workspaceFieldsOnly = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(workspaceId);
        return mapResponse(workspaceFieldsOnly);
    }

    public TaskCustomFieldResponse initializeWorkspaceField(String workspaceId, TaskCustomFieldInitializeRequest taskCustomFieldInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, workspaceId, null);
        log.info("Initialize workspace task custom field has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        TaskCustomFieldInitializeVo taskCustomFieldInitializeVo = taskCustomFieldVoConverter.map(taskCustomFieldInitializeRequest, workspaceId, null);
        return validateAndInitializeFieldWithOptions(currentAccountId, currentAccountSessionId, taskCustomFieldInitializeVo);
    }

    public TaskCustomFieldResponse initializeProjectOwnField(String projectId, TaskCustomFieldInitializeRequest taskCustomFieldInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, projectDto.getWorkspaceId(), projectId);
        log.info("Initialize project own task custom field has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        TaskCustomFieldInitializeVo taskCustomFieldInitializeVo = taskCustomFieldVoConverter.map(taskCustomFieldInitializeRequest, projectDto.getWorkspaceId(), projectId);
        return validateAndInitializeFieldWithOptions(currentAccountId, currentAccountSessionId, taskCustomFieldInitializeVo);
    }

    public TaskCustomFieldResponse updateFieldNameAndSettings(String taskCustomFieldId, TaskCustomFieldUpdateRequest taskCustomFieldUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, taskCustomFieldDto);
        log.info("Update task custom field has started. currentAccountId: {}, taskCustomFieldId: {}", currentAccountId, taskCustomFieldId);
        TaskCustomFieldUpdateVo taskCustomFieldUpdateVo = taskCustomFieldVoConverter.map(taskCustomFieldUpdateRequest, taskCustomFieldId);
        taskCustomFieldDefinitionValidator.validateSettingsOfFieldUpdate(taskCustomFieldDto, taskCustomFieldUpdateVo);
        TaskCustomFieldDto updatedTaskCustomFieldDto = taskCustomFieldService.updateNameAndSettings(taskCustomFieldUpdateVo);
        taskCustomFieldActivityService.initializeTaskCustomFieldNameAndSettingsChangedActivities(currentAccountId, currentAccountSessionId, taskCustomFieldDto, updatedTaskCustomFieldDto);
        return mapResponse(updatedTaskCustomFieldDto);
    }

    public BaseResponse removeFieldAndItsValues(String taskCustomFieldId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, taskCustomFieldDto);
        log.info("Remove task custom field has started. currentAccountId: {}, taskCustomFieldId: {}", currentAccountId, taskCustomFieldId);
        taskCustomFieldService.removeFieldAndItsValues(taskCustomFieldId, currentAccountId);
        taskCustomFieldActivityService.initializeTaskCustomFieldRemovedActivity(currentAccountId, currentAccountSessionId, taskCustomFieldDto);
        return new BaseResponse();
    }

    public BaseResponse reorderWorkspaceFields(String workspaceId, TaskCustomFieldReorderRequest taskCustomFieldReorderRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, workspaceId, null);
        log.info("Reorder workspace task custom fields has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        taskCustomFieldService.reorderFieldsOfWorkspaceOrProjectScope(workspaceId, null, taskCustomFieldReorderRequest.getOrderedTaskCustomFieldIds());
        taskCustomFieldActivityService.initializeTaskCustomFieldOrderChangedActivity(currentAccountId, currentAccountSessionId, workspaceId, null);
        return new BaseResponse();
    }

    public BaseResponse reorderProjectOwnFields(String projectId, TaskCustomFieldReorderRequest taskCustomFieldReorderRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, projectDto.getWorkspaceId(), projectId);
        log.info("Reorder project own task custom fields has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        taskCustomFieldService.reorderFieldsOfWorkspaceOrProjectScope(projectDto.getWorkspaceId(), projectId, taskCustomFieldReorderRequest.getOrderedTaskCustomFieldIds());
        taskCustomFieldActivityService.initializeTaskCustomFieldOrderChangedActivity(currentAccountId, currentAccountSessionId, projectDto.getWorkspaceId(), projectId);
        return new BaseResponse();
    }

    public TaskCustomFieldOptionResponse initializeOption(String taskCustomFieldId, TaskCustomFieldOptionRequest taskCustomFieldOptionRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldAccessValidator.validateCanAddOption(currentAccountId, taskCustomFieldDto);
        taskCustomFieldDefinitionValidator.validateFieldTypeAcceptsOptions(taskCustomFieldDto);
        log.info("Initialize task custom field option has started. currentAccountId: {}, taskCustomFieldId: {}", currentAccountId, taskCustomFieldId);
        TaskCustomFieldOptionVo taskCustomFieldOptionVo = taskCustomFieldVoConverter.map(taskCustomFieldOptionRequest);
        taskCustomFieldDefinitionValidator.validateOptionColor(taskCustomFieldOptionVo);
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = taskCustomFieldOptionService.initializeOption(taskCustomFieldId, taskCustomFieldOptionVo);
        taskCustomFieldActivityService.initializeTaskCustomFieldOptionInitializedActivity(currentAccountId, currentAccountSessionId, taskCustomFieldDto, taskCustomFieldOptionDto);
        return mapResponse(taskCustomFieldOptionDto);
    }

    public TaskCustomFieldOptionResponse updateOptionLabelAndColor(String taskCustomFieldId, String taskCustomFieldOptionId, TaskCustomFieldOptionRequest taskCustomFieldOptionRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, taskCustomFieldDto);
        TaskCustomFieldOptionDto taskCustomFieldOptionDtoBeforeUpdate = retrieveOptionAndValidateItIsInField(taskCustomFieldId, taskCustomFieldOptionId);
        log.info("Update task custom field option has started. currentAccountId: {}, taskCustomFieldOptionId: {}", currentAccountId, taskCustomFieldOptionId);
        TaskCustomFieldOptionVo taskCustomFieldOptionVo = taskCustomFieldVoConverter.map(taskCustomFieldOptionRequest);
        taskCustomFieldDefinitionValidator.validateOptionColor(taskCustomFieldOptionVo);
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = taskCustomFieldOptionService.updateLabelAndColor(taskCustomFieldOptionId, taskCustomFieldOptionVo);
        taskCustomFieldActivityService.initializeTaskCustomFieldOptionLabelAndColorChangedActivities(currentAccountId, currentAccountSessionId, taskCustomFieldDto, taskCustomFieldOptionDtoBeforeUpdate, taskCustomFieldOptionDto);
        return mapResponse(taskCustomFieldOptionDto);
    }

    public BaseResponse removeOptionKeepingTaskValues(String taskCustomFieldId, String taskCustomFieldOptionId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, taskCustomFieldDto);
        TaskCustomFieldOptionDto taskCustomFieldOptionDtoBeforeRemove = retrieveOptionAndValidateItIsInField(taskCustomFieldId, taskCustomFieldOptionId);
        log.info("Remove task custom field option has started. currentAccountId: {}, taskCustomFieldOptionId: {}", currentAccountId, taskCustomFieldOptionId);
        taskCustomFieldOptionService.removeOptionKeepingTaskValues(taskCustomFieldOptionId, currentAccountId);
        taskCustomFieldActivityService.initializeTaskCustomFieldOptionRemovedActivity(currentAccountId, currentAccountSessionId, taskCustomFieldDto, taskCustomFieldOptionDtoBeforeRemove);
        return new BaseResponse();
    }

    public BaseResponse reorderOptionsOfField(String taskCustomFieldId, TaskCustomFieldOptionReorderRequest taskCustomFieldOptionReorderRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomFieldId);
        taskCustomFieldAccessValidator.validateCanChangeFieldDefinition(currentAccountId, taskCustomFieldDto);
        log.info("Reorder task custom field options has started. currentAccountId: {}, taskCustomFieldId: {}", currentAccountId, taskCustomFieldId);
        taskCustomFieldOptionService.reorderOptionsOfField(taskCustomFieldId, taskCustomFieldOptionReorderRequest.getOrderedTaskCustomFieldOptionIds());
        taskCustomFieldActivityService.initializeTaskCustomFieldOptionOrderChangedActivity(currentAccountId, currentAccountSessionId, taskCustomFieldDto);
        return new BaseResponse();
    }

    private TaskCustomFieldResponse validateAndInitializeFieldWithOptions(String currentAccountId, String currentAccountSessionId, TaskCustomFieldInitializeVo taskCustomFieldInitializeVo) {
        taskCustomFieldDefinitionValidator.validateSettingsAndOptionsOfNewField(taskCustomFieldInitializeVo);
        TaskCustomFieldDto taskCustomFieldDto = taskCustomFieldService.initializeFieldWithOptions(taskCustomFieldInitializeVo);
        taskCustomFieldActivityService.initializeTaskCustomFieldInitializedActivity(currentAccountId, currentAccountSessionId, taskCustomFieldDto);
        return mapResponse(taskCustomFieldDto);
    }

    private TaskCustomFieldOptionDto retrieveOptionAndValidateItIsInField(String taskCustomFieldId, String taskCustomFieldOptionId) {
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = taskCustomFieldOptionRetrieveService.retrieveActiveOption(taskCustomFieldOptionId);
        if (!taskCustomFieldOptionDto.getTaskCustomFieldId().equals(taskCustomFieldId)) {
            throw new NoAccessException();
        }
        return taskCustomFieldOptionDto;
    }

    private TaskCustomFieldListingResponse mapResponse(List<TaskCustomFieldDto> taskCustomFieldDtos) {
        TaskCustomFieldListingResponse taskCustomFieldListingResponse = new TaskCustomFieldListingResponse();
        taskCustomFieldListingResponse.setTaskCustomFieldDtoList(taskCustomFieldDtos);
        return taskCustomFieldListingResponse;
    }

    private TaskCustomFieldResponse mapResponse(TaskCustomFieldDto taskCustomFieldDto) {
        TaskCustomFieldResponse taskCustomFieldResponse = new TaskCustomFieldResponse();
        taskCustomFieldResponse.setTaskCustomFieldDto(taskCustomFieldDto);
        return taskCustomFieldResponse;
    }

    private TaskCustomFieldOptionResponse mapResponse(TaskCustomFieldOptionDto taskCustomFieldOptionDto) {
        TaskCustomFieldOptionResponse taskCustomFieldOptionResponse = new TaskCustomFieldOptionResponse();
        taskCustomFieldOptionResponse.setTaskCustomFieldOptionDto(taskCustomFieldOptionDto);
        return taskCustomFieldOptionResponse;
    }
}

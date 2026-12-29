package co.jinear.core.service.task.customfield;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.repository.task.TaskCustomFieldRepository;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldOperationService {

    public static final int MAX_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE = 50;

    private static final String MAX_FIELD_COUNT_EXCEEDED_MESSAGE_KEY = "task.custom-field.max-count-exceeded";
    private static final String NAME_TAKEN_MESSAGE_KEY = "task.custom-field.name-taken";
    private static final String REORDER_LIST_MISMATCH_MESSAGE_KEY = "task.custom-field.reorder-list-mismatch";

    private final TaskCustomFieldRepository taskCustomFieldRepository;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskCustomFieldOptionOperationService taskCustomFieldOptionOperationService;
    private final TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;
    private final PassiveService passiveService;

    @Transactional
    public TaskCustomFieldDto initializeFieldWithOptions(TaskCustomFieldInitializeVo taskCustomFieldInitializeVo) {
        log.info("Initialize task custom field has started. taskCustomFieldInitializeVo: {}", taskCustomFieldInitializeVo);
        String workspaceId = taskCustomFieldInitializeVo.getWorkspaceId();
        String projectIdOrNullForWorkspaceFields = taskCustomFieldInitializeVo.getProjectId();
        String name = StringUtils.trim(taskCustomFieldInitializeVo.getName());
        validateScopeHasFewerThanMaxFields(workspaceId, projectIdOrNullForWorkspaceFields);
        validateNameIsNotTakenIgnoringCase(workspaceId, projectIdOrNullForWorkspaceFields, name, null);
        int order = taskCustomFieldRetrieveService.retrieveNextAvailableOrderNoOfWorkspaceOrProjectScope(workspaceId, projectIdOrNullForWorkspaceFields);
        TaskCustomField taskCustomField = toEntity(taskCustomFieldInitializeVo, name, order);
        TaskCustomField saved = taskCustomFieldRepository.saveAndFlush(taskCustomField);
        List<TaskCustomFieldOptionVo> initialOptions = Optional.ofNullable(taskCustomFieldInitializeVo.getInitialOptions()).orElseGet(List::of);
        taskCustomFieldOptionOperationService.initializeOptionsOfNewField(saved.getTaskCustomFieldId(), initialOptions);
        return taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(saved.getTaskCustomFieldId());
    }

    @Transactional
    public TaskCustomFieldDto updateNameAndSettings(TaskCustomFieldUpdateVo taskCustomFieldUpdateVo) {
        log.info("Update task custom field has started. taskCustomFieldUpdateVo: {}", taskCustomFieldUpdateVo);
        TaskCustomField taskCustomField = taskCustomFieldRetrieveService.retrieveActiveKnownTypeEntity(taskCustomFieldUpdateVo.getTaskCustomFieldId());
        String name = StringUtils.trim(taskCustomFieldUpdateVo.getName());
        validateNameIsNotTakenIgnoringCase(taskCustomField.getWorkspaceId(), taskCustomField.getProjectId(), name, taskCustomField.getTaskCustomFieldId());
        taskCustomField.setName(name);
        taskCustomField.setDescription(StringUtils.trimToNull(taskCustomFieldUpdateVo.getDescription()));
        taskCustomField.setMembersCanAddOptions(Boolean.TRUE.equals(taskCustomFieldUpdateVo.getMembersCanAddOptions()));
        taskCustomField.setMaxDecimalPlaces(maxDecimalPlacesForTypeOrNull(taskCustomField.getFieldType(), taskCustomFieldUpdateVo.getMaxDecimalPlaces()));
        taskCustomField.setRequired(Boolean.TRUE.equals(taskCustomFieldUpdateVo.getRequired()));
        taskCustomField.setShowOnCard(Boolean.TRUE.equals(taskCustomFieldUpdateVo.getShowOnCard()));
        taskCustomField.setIcon(taskCustomFieldUpdateVo.getIcon());
        taskCustomField.setIconColor(StringUtils.defaultIfEmpty(taskCustomFieldUpdateVo.getIconColor(), null));
        taskCustomFieldRepository.saveAndFlush(taskCustomField);
        return taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(taskCustomField.getTaskCustomFieldId());
    }

    @Transactional
    public void removeFieldAndItsValues(String taskCustomFieldId, String performingAccountId) {
        TaskCustomField taskCustomField = taskCustomFieldRetrieveService.retrieveActiveKnownTypeEntity(taskCustomFieldId);
        String passiveId = passiveService.createUserActionPassive(performingAccountId);
        log.info("Remove task custom field has started. taskCustomFieldId: {}, passiveId: {}", taskCustomFieldId, passiveId);
        taskCustomField.setPassiveId(passiveId);
        taskCustomFieldRepository.saveAndFlush(taskCustomField);
        taskCustomFieldValueOperationService.passivizeValuesOfFieldOnAllTasks(taskCustomFieldId, passiveId);
        List<TaskCustomField> remainingFieldsOfScope = retrieveKnownTypeEntitiesOfWorkspaceOrProjectScope(taskCustomField.getWorkspaceId(), taskCustomField.getProjectId());
        assignOrderOfListPosition(remainingFieldsOfScope);
        taskCustomFieldRepository.saveAll(remainingFieldsOfScope);
    }

    @Transactional
    public void reorderFieldsOfWorkspaceOrProjectScope(String workspaceId, String projectIdOrNullForWorkspaceFields, List<String> orderedTaskCustomFieldIds) {
        log.info("Reorder task custom fields of workspace or project scope has started. workspaceId: {}, projectIdOrNullForWorkspaceFields: {}, orderedTaskCustomFieldIds: {}", workspaceId, projectIdOrNullForWorkspaceFields, orderedTaskCustomFieldIds);
        List<TaskCustomField> knownTypeFieldsOfScope = retrieveKnownTypeEntitiesOfWorkspaceOrProjectScope(workspaceId, projectIdOrNullForWorkspaceFields);
        validateOrderedIdsAreExactlyTheFieldsOfScope(knownTypeFieldsOfScope, orderedTaskCustomFieldIds);
        Map<String, TaskCustomField> fieldsById = knownTypeFieldsOfScope.stream()
                .collect(Collectors.toMap(TaskCustomField::getTaskCustomFieldId, Function.identity()));
        List<TaskCustomField> orderedFields = orderedTaskCustomFieldIds.stream()
                .map(fieldsById::get)
                .toList();
        assignOrderOfListPosition(orderedFields);
        taskCustomFieldRepository.saveAll(orderedFields);
    }

    private List<TaskCustomField> retrieveKnownTypeEntitiesOfWorkspaceOrProjectScope(String workspaceId, String projectIdOrNullForWorkspaceFields) {
        List<TaskCustomField> activeFieldsOfScope = Objects.isNull(projectIdOrNullForWorkspaceFields)
                ? taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderAsc(workspaceId)
                : taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderAsc(workspaceId, projectIdOrNullForWorkspaceFields);
        return activeFieldsOfScope.stream()
                .filter(this::hasKnownType)
                .toList();
    }

    private boolean hasKnownType(TaskCustomField taskCustomField) {
        return Objects.nonNull(taskCustomField.getFieldType());
    }

    private TaskCustomField toEntity(TaskCustomFieldInitializeVo taskCustomFieldInitializeVo, String name, int order) {
        TaskCustomFieldType fieldType = taskCustomFieldInitializeVo.getFieldType();
        TaskCustomField taskCustomField = new TaskCustomField();
        taskCustomField.setWorkspaceId(taskCustomFieldInitializeVo.getWorkspaceId());
        taskCustomField.setProjectId(taskCustomFieldInitializeVo.getProjectId());
        taskCustomField.setName(name);
        taskCustomField.setDescription(StringUtils.trimToNull(taskCustomFieldInitializeVo.getDescription()));
        taskCustomField.setFieldType(fieldType);
        taskCustomField.setOrder(order);
        taskCustomField.setAllowMultipleValues(Boolean.TRUE.equals(taskCustomFieldInitializeVo.getAllowMultipleValues()));
        taskCustomField.setMembersCanAddOptions(Boolean.TRUE.equals(taskCustomFieldInitializeVo.getMembersCanAddOptions()));
        taskCustomField.setMaxDecimalPlaces(maxDecimalPlacesForTypeOrNull(fieldType, taskCustomFieldInitializeVo.getMaxDecimalPlaces()));
        taskCustomField.setRequired(Boolean.TRUE.equals(taskCustomFieldInitializeVo.getRequired()));
        taskCustomField.setShowOnCard(Boolean.TRUE.equals(taskCustomFieldInitializeVo.getShowOnCard()));
        taskCustomField.setIcon(taskCustomFieldInitializeVo.getIcon());
        taskCustomField.setIconColor(StringUtils.defaultIfEmpty(taskCustomFieldInitializeVo.getIconColor(), null));
        return taskCustomField;
    }

    private Integer maxDecimalPlacesForTypeOrNull(TaskCustomFieldType fieldType, Integer maxDecimalPlaces) {
        if (!TaskCustomFieldType.NUMBER.equals(fieldType)) {
            return null;
        }
        return Optional.ofNullable(maxDecimalPlaces).orElse(0);
    }

    private void assignOrderOfListPosition(List<TaskCustomField> taskCustomFields) {
        IntStream.range(0, taskCustomFields.size())
                .forEach(order -> taskCustomFields.get(order).setOrder(order));
    }

    private void validateScopeHasFewerThanMaxFields(String workspaceId, String projectIdOrNullForWorkspaceFields) {
        long activeFieldCountOfScope = taskCustomFieldRetrieveService.countActiveFieldsOfWorkspaceOrProjectScope(workspaceId, projectIdOrNullForWorkspaceFields);
        if (activeFieldCountOfScope >= MAX_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE) {
            throw new BusinessException(MAX_FIELD_COUNT_EXCEEDED_MESSAGE_KEY, MAX_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE);
        }
    }

    private void validateNameIsNotTakenIgnoringCase(String workspaceId, String projectIdOrNullForWorkspaceFields, String name, String excludedTaskCustomFieldId) {
        if (taskCustomFieldRetrieveService.isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(workspaceId, projectIdOrNullForWorkspaceFields, name, excludedTaskCustomFieldId)) {
            throw new BusinessException(NAME_TAKEN_MESSAGE_KEY, name);
        }
    }

    private void validateOrderedIdsAreExactlyTheFieldsOfScope(List<TaskCustomField> knownTypeFieldsOfScope, List<String> orderedTaskCustomFieldIds) {
        Set<String> existingIds = knownTypeFieldsOfScope.stream()
                .map(TaskCustomField::getTaskCustomFieldId)
                .collect(Collectors.toSet());
        Set<String> submittedIds = new HashSet<>(orderedTaskCustomFieldIds);
        if (submittedIds.size() != orderedTaskCustomFieldIds.size() || !existingIds.equals(submittedIds)) {
            throw new BusinessException(REORDER_LIST_MISMATCH_MESSAGE_KEY);
        }
    }
}

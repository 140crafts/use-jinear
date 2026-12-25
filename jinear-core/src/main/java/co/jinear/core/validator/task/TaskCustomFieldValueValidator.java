package co.jinear.core.validator.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.CHECKBOX;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.DATE;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.MEMBER;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.NUMBER;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.SELECT;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.TEXT;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskCustomFieldValueValidator {

    public static final int MAX_TEXT_VALUE_LENGTH = 1024;
    // A JavaScript number keeps only 15 digits exactly, so a longer value would change in the browser.
    public static final int MAX_DIGITS_OF_NUMBER_VALUE = 15;

    private static final String NOT_AVAILABLE_IN_TASK_PROJECT_MESSAGE_KEY = "task.custom-field.not-available-in-task-project";
    private static final String DUPLICATE_FIELD_MESSAGE_KEY = "task.custom-field.value.duplicate-field";
    private static final String REQUIRED_MISSING_MESSAGE_KEY = "task.custom-field.value.required-missing";
    private static final String REQUIRED_CANNOT_CLEAR_MESSAGE_KEY = "task.custom-field.value.required-cannot-clear";
    private static final String VALUE_MISSING_MESSAGE_KEY = "task.custom-field.value.missing";
    private static final String VALUE_NOT_FOR_TYPE_MESSAGE_KEY = "task.custom-field.value.not-for-type";
    private static final String TEXT_TOO_LONG_MESSAGE_KEY = "task.custom-field.value.text-too-long";
    private static final String TOO_MANY_DIGITS_MESSAGE_KEY = "task.custom-field.value.too-many-digits";
    private static final String TOO_MANY_DECIMAL_PLACES_MESSAGE_KEY = "task.custom-field.value.too-many-decimal-places";
    private static final String SINGLE_VALUE_ONLY_MESSAGE_KEY = "task.custom-field.value.single-value-only";
    private static final String DUPLICATE_ID_MESSAGE_KEY = "task.custom-field.value.duplicate-id";
    private static final String OPTION_NOT_ACTIVE_IN_FIELD_MESSAGE_KEY = "task.custom-field.value.option-not-active-in-field";
    private static final String NOT_PROJECT_MEMBER_MESSAGE_KEY = "task.custom-field.value.not-project-member";

    private final ProjectMemberRetrieveService projectMemberRetrieveService;

    public void validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(TaskCustomFieldDto taskCustomFieldDto, TaskDto taskDto) {
        validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(taskCustomFieldDto, taskDto.getWorkspaceId(), taskDto.getProjectId());
    }

    public void validateValueAgainstFieldTypeAndSettings(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldValueVo taskCustomFieldValueVo, String taskProjectId) {
        TaskCustomFieldType fieldType = taskCustomFieldDto.getFieldType();
        validateExactlyTheValueOfTheFieldTypeIsGiven(taskCustomFieldDto, taskCustomFieldValueVo);
        switch (fieldType) {
            case TEXT -> validateTextValueLength(taskCustomFieldValueVo);
            case NUMBER -> validateNumberDigitsAndDecimalPlaces(taskCustomFieldDto, taskCustomFieldValueVo);
            case SELECT -> validateOptionIdsAreActiveOptionsOfField(taskCustomFieldDto, taskCustomFieldValueVo);
            case MEMBER -> validateAccountIdsAreTaskProjectMembers(taskCustomFieldDto, taskCustomFieldValueVo, taskProjectId);
        }
    }

    public void validateFieldIsNotRequiredBeforeClear(TaskCustomFieldDto taskCustomFieldDto) {
        if (Boolean.TRUE.equals(taskCustomFieldDto.getRequired())) {
            throw new BusinessException(REQUIRED_CANNOT_CLEAR_MESSAGE_KEY, taskCustomFieldDto.getName());
        }
    }

    public void validateValuesAndRequiredFieldsOfNewTask(List<TaskCustomFieldDto> workspaceAndProjectFieldsCombined, List<TaskCustomFieldValueVo> valuesOfNewTask, String taskProjectId) {
        Map<String, TaskCustomFieldDto> workspaceAndProjectFieldsById = workspaceAndProjectFieldsCombined.stream()
                .collect(Collectors.toMap(TaskCustomFieldDto::getTaskCustomFieldId, Function.identity()));
        validateEachFieldIsGivenOnce(valuesOfNewTask);
        valuesOfNewTask.forEach(valueOfNewTask -> validateValueOfNewTask(workspaceAndProjectFieldsById, valueOfNewTask, taskProjectId));
        validateRequiredFieldsHaveValues(workspaceAndProjectFieldsCombined, valuesOfNewTask);
    }

    private void validateValueOfNewTask(Map<String, TaskCustomFieldDto> workspaceAndProjectFieldsById, TaskCustomFieldValueVo taskCustomFieldValueVo, String taskProjectId) {
        TaskCustomFieldDto taskCustomFieldDto = Optional.ofNullable(workspaceAndProjectFieldsById.get(taskCustomFieldValueVo.getTaskCustomFieldId()))
                .orElseThrow(() -> new BusinessException(NOT_AVAILABLE_IN_TASK_PROJECT_MESSAGE_KEY));
        validateValueAgainstFieldTypeAndSettings(taskCustomFieldDto, taskCustomFieldValueVo, taskProjectId);
    }

    private void validateEachFieldIsGivenOnce(List<TaskCustomFieldValueVo> valuesOfNewTask) {
        long distinctFieldCount = valuesOfNewTask.stream()
                .map(TaskCustomFieldValueVo::getTaskCustomFieldId)
                .distinct()
                .count();
        if (distinctFieldCount != valuesOfNewTask.size()) {
            throw new BusinessException(DUPLICATE_FIELD_MESSAGE_KEY);
        }
    }

    private void validateRequiredFieldsHaveValues(List<TaskCustomFieldDto> workspaceAndProjectFieldsCombined, List<TaskCustomFieldValueVo> valuesOfNewTask) {
        Set<String> filledFieldIds = valuesOfNewTask.stream()
                .map(TaskCustomFieldValueVo::getTaskCustomFieldId)
                .collect(Collectors.toSet());
        List<String> namesOfRequiredFieldsWithoutValue = workspaceAndProjectFieldsCombined.stream()
                .filter(taskCustomFieldDto -> Boolean.TRUE.equals(taskCustomFieldDto.getRequired()))
                .filter(taskCustomFieldDto -> !filledFieldIds.contains(taskCustomFieldDto.getTaskCustomFieldId()))
                .map(TaskCustomFieldDto::getName)
                .toList();
        if (!namesOfRequiredFieldsWithoutValue.isEmpty()) {
            String joinedNames = String.join(", ", namesOfRequiredFieldsWithoutValue);
            throw new BusinessException(REQUIRED_MISSING_MESSAGE_KEY, joinedNames);
        }
    }

    private void validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(TaskCustomFieldDto taskCustomFieldDto, String taskWorkspaceId, String taskProjectId) {
        boolean sameWorkspace = taskCustomFieldDto.getWorkspaceId().equals(taskWorkspaceId);
        boolean workspaceFieldOrFieldOfTaskProject = Objects.isNull(taskCustomFieldDto.getProjectId()) || taskCustomFieldDto.getProjectId().equals(taskProjectId);
        if (!sameWorkspace || !workspaceFieldOrFieldOfTaskProject) {
            throw new BusinessException(NOT_AVAILABLE_IN_TASK_PROJECT_MESSAGE_KEY);
        }
    }

    private void validateExactlyTheValueOfTheFieldTypeIsGiven(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldValueVo taskCustomFieldValueVo) {
        Set<TaskCustomFieldType> fieldTypesOfTheGivenValues = fieldTypesOfTheGivenValues(taskCustomFieldValueVo);
        if (fieldTypesOfTheGivenValues.isEmpty()) {
            throw new BusinessException(VALUE_MISSING_MESSAGE_KEY, taskCustomFieldDto.getName());
        }
        if (!fieldTypesOfTheGivenValues.equals(EnumSet.of(taskCustomFieldDto.getFieldType()))) {
            throw new BusinessException(VALUE_NOT_FOR_TYPE_MESSAGE_KEY, taskCustomFieldDto.getName(), taskCustomFieldDto.getFieldType().name());
        }
    }

    private Set<TaskCustomFieldType> fieldTypesOfTheGivenValues(TaskCustomFieldValueVo taskCustomFieldValueVo) {
        Set<TaskCustomFieldType> fieldTypesOfTheGivenValues = EnumSet.noneOf(TaskCustomFieldType.class);
        addFieldTypeIfItsValueIsGiven(fieldTypesOfTheGivenValues, TEXT, StringUtils.isNotBlank(taskCustomFieldValueVo.getTextValue()));
        addFieldTypeIfItsValueIsGiven(fieldTypesOfTheGivenValues, NUMBER, Objects.nonNull(taskCustomFieldValueVo.getNumberValue()));
        addFieldTypeIfItsValueIsGiven(fieldTypesOfTheGivenValues, SELECT, isNotEmpty(taskCustomFieldValueVo.getOptionIds()));
        addFieldTypeIfItsValueIsGiven(fieldTypesOfTheGivenValues, MEMBER, isNotEmpty(taskCustomFieldValueVo.getAccountIds()));
        addFieldTypeIfItsValueIsGiven(fieldTypesOfTheGivenValues, DATE, Objects.nonNull(taskCustomFieldValueVo.getDateValue()));
        addFieldTypeIfItsValueIsGiven(fieldTypesOfTheGivenValues, CHECKBOX, Objects.nonNull(taskCustomFieldValueVo.getBooleanValue()));
        return fieldTypesOfTheGivenValues;
    }

    private void addFieldTypeIfItsValueIsGiven(Set<TaskCustomFieldType> fieldTypesOfTheGivenValues, TaskCustomFieldType inputType, boolean given) {
        if (given) {
            fieldTypesOfTheGivenValues.add(inputType);
        }
    }

    private boolean isNotEmpty(List<String> ids) {
        return Objects.nonNull(ids) && !ids.isEmpty();
    }

    private void validateTextValueLength(TaskCustomFieldValueVo taskCustomFieldValueVo) {
        String text = taskCustomFieldValueVo.getTextValue().trim();
        if (text.length() > MAX_TEXT_VALUE_LENGTH) {
            throw new BusinessException(TEXT_TOO_LONG_MESSAGE_KEY, MAX_TEXT_VALUE_LENGTH);
        }
    }

    private void validateNumberDigitsAndDecimalPlaces(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldValueVo taskCustomFieldValueVo) {
        BigDecimal number = taskCustomFieldValueVo.getNumberValue().stripTrailingZeros();
        int decimals = Math.max(number.scale(), 0);
        int digitsBeforeDecimalPoint = Math.max(number.precision() - number.scale(), 0);
        int digits = digitsBeforeDecimalPoint + decimals;
        int allowedDecimalPlaces = Optional.ofNullable(taskCustomFieldDto.getMaxDecimalPlaces()).orElse(0);
        if (digits > MAX_DIGITS_OF_NUMBER_VALUE) {
            throw new BusinessException(TOO_MANY_DIGITS_MESSAGE_KEY, MAX_DIGITS_OF_NUMBER_VALUE);
        }
        if (decimals > allowedDecimalPlaces) {
            throw new BusinessException(TOO_MANY_DECIMAL_PLACES_MESSAGE_KEY, taskCustomFieldDto.getName(), allowedDecimalPlaces);
        }
    }

    private void validateOptionIdsAreActiveOptionsOfField(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldValueVo taskCustomFieldValueVo) {
        List<String> optionIds = taskCustomFieldValueVo.getOptionIds();
        validateIdsAreDistinctAndSingleUnlessMultipleValuesAllowed(taskCustomFieldDto, optionIds);
        Set<String> activeOptionIds = taskCustomFieldDto.getActiveOptions().stream()
                .map(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId)
                .collect(Collectors.toSet());
        if (!activeOptionIds.containsAll(optionIds)) {
            throw new BusinessException(OPTION_NOT_ACTIVE_IN_FIELD_MESSAGE_KEY, taskCustomFieldDto.getName());
        }
    }

    private void validateAccountIdsAreTaskProjectMembers(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldValueVo taskCustomFieldValueVo, String taskProjectId) {
        List<String> accountIds = taskCustomFieldValueVo.getAccountIds();
        validateIdsAreDistinctAndSingleUnlessMultipleValuesAllowed(taskCustomFieldDto, accountIds);
        if (!projectMemberRetrieveService.isAllProjectMember(accountIds, taskProjectId)) {
            throw new BusinessException(NOT_PROJECT_MEMBER_MESSAGE_KEY);
        }
    }

    private void validateIdsAreDistinctAndSingleUnlessMultipleValuesAllowed(TaskCustomFieldDto taskCustomFieldDto, List<String> ids) {
        Set<String> distinctIds = new HashSet<>(ids);
        if (distinctIds.size() != ids.size()) {
            throw new BusinessException(DUPLICATE_ID_MESSAGE_KEY);
        }
        if (ids.size() > 1 && !Boolean.TRUE.equals(taskCustomFieldDto.getAllowMultipleValues())) {
            throw new BusinessException(SINGLE_VALUE_ONLY_MESSAGE_KEY, taskCustomFieldDto.getName());
        }
    }
}

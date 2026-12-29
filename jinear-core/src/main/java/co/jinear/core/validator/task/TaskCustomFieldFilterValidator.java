package co.jinear.core.validator.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskCustomFieldFilterValidator {

    private static final String DUPLICATE_FIELD_MESSAGE_KEY = "task.custom-field.value.duplicate-field";
    private static final String FIELD_NOT_AVAILABLE_MESSAGE_KEY = "task.custom-field.filter.field-not-available";
    private static final String TYPE_NOT_SUPPORTED_MESSAGE_KEY = "task.custom-field.filter.type-not-supported";
    private static final String FILTER_NOT_FOR_TYPE_MESSAGE_KEY = "task.custom-field.filter.not-for-type";
    private static final String FILTER_MISSING_MESSAGE_KEY = "task.custom-field.filter.missing";
    private static final String FROM_AFTER_TO_MESSAGE_KEY = "task.custom-field.filter.from-after-to";

    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    public void validateFieldsAreAvailableAndFiltersMatchFieldTypes(List<TaskCustomFieldFilterVo> taskCustomFieldFilterVos, String workspaceId, String projectIdOrNullWhenOnlyWorkspaceFieldsAreAvailable) {
        if (CollectionUtils.isEmpty(taskCustomFieldFilterVos)) {
            return;
        }
        validateEachFieldIsFilteredOnce(taskCustomFieldFilterVos);
        Map<String, TaskCustomFieldDto> availableFieldsById = retrieveAvailableFieldsById(workspaceId, projectIdOrNullWhenOnlyWorkspaceFieldsAreAvailable);
        taskCustomFieldFilterVos.forEach(taskCustomFieldFilterVo -> validateFilter(taskCustomFieldFilterVo, availableFieldsById));
    }

    private void validateEachFieldIsFilteredOnce(List<TaskCustomFieldFilterVo> taskCustomFieldFilterVos) {
        long distinctFieldCount = taskCustomFieldFilterVos.stream()
                .map(TaskCustomFieldFilterVo::getTaskCustomFieldId)
                .distinct()
                .count();
        if (distinctFieldCount != taskCustomFieldFilterVos.size()) {
            throw new BusinessException(DUPLICATE_FIELD_MESSAGE_KEY);
        }
    }

    private Map<String, TaskCustomFieldDto> retrieveAvailableFieldsById(String workspaceId, String projectIdOrNullWhenOnlyWorkspaceFieldsAreAvailable) {
        List<TaskCustomFieldDto> availableFields = Objects.isNull(projectIdOrNullWhenOnlyWorkspaceFieldsAreAvailable)
                ? taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(workspaceId)
                : taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(workspaceId, projectIdOrNullWhenOnlyWorkspaceFieldsAreAvailable);
        return availableFields.stream()
                .collect(Collectors.toMap(TaskCustomFieldDto::getTaskCustomFieldId, Function.identity()));
    }

    private void validateFilter(TaskCustomFieldFilterVo taskCustomFieldFilterVo, Map<String, TaskCustomFieldDto> availableFieldsById) {
        TaskCustomFieldDto taskCustomFieldDto = Optional.of(taskCustomFieldFilterVo)
                .map(TaskCustomFieldFilterVo::getTaskCustomFieldId)
                .map(availableFieldsById::get)
                .orElseThrow(() -> new BusinessException(FIELD_NOT_AVAILABLE_MESSAGE_KEY));
        validateFilterIsOnlyForTypeOfField(taskCustomFieldDto, taskCustomFieldFilterVo);
        validateFromIsNotAfterTo(taskCustomFieldDto, taskCustomFieldFilterVo.getNumberFrom(), taskCustomFieldFilterVo.getNumberTo());
        validateFromIsNotAfterTo(taskCustomFieldDto, taskCustomFieldFilterVo.getDateFrom(), taskCustomFieldFilterVo.getDateTo());
    }

    private void validateFilterIsOnlyForTypeOfField(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldFilterVo taskCustomFieldFilterVo) {
        String fieldName = taskCustomFieldDto.getName();
        TaskCustomFieldType fieldType = taskCustomFieldDto.getFieldType();
        if (TaskCustomFieldType.TEXT.equals(fieldType)) {
            throw new BusinessException(TYPE_NOT_SUPPORTED_MESSAGE_KEY, fieldName, fieldType);
        }
        Set<TaskCustomFieldType> fieldTypesOfGivenFilters = retrieveFieldTypesOfGivenFilters(taskCustomFieldFilterVo);
        if (fieldTypesOfGivenFilters.isEmpty()) {
            throw new BusinessException(FILTER_MISSING_MESSAGE_KEY, fieldName);
        }
        if (!fieldTypesOfGivenFilters.equals(Set.of(fieldType))) {
            throw new BusinessException(FILTER_NOT_FOR_TYPE_MESSAGE_KEY, fieldName, fieldType);
        }
    }

    private Set<TaskCustomFieldType> retrieveFieldTypesOfGivenFilters(TaskCustomFieldFilterVo taskCustomFieldFilterVo) {
        Set<TaskCustomFieldType> fieldTypes = EnumSet.noneOf(TaskCustomFieldType.class);
        if (!CollectionUtils.isEmpty(taskCustomFieldFilterVo.getOptionIds())) {
            fieldTypes.add(TaskCustomFieldType.SELECT);
        }
        if (!CollectionUtils.isEmpty(taskCustomFieldFilterVo.getAccountIds())) {
            fieldTypes.add(TaskCustomFieldType.MEMBER);
        }
        if (Objects.nonNull(taskCustomFieldFilterVo.getBooleanValue())) {
            fieldTypes.add(TaskCustomFieldType.CHECKBOX);
        }
        if (Objects.nonNull(taskCustomFieldFilterVo.getNumberFrom()) || Objects.nonNull(taskCustomFieldFilterVo.getNumberTo())) {
            fieldTypes.add(TaskCustomFieldType.NUMBER);
        }
        if (Objects.nonNull(taskCustomFieldFilterVo.getDateFrom()) || Objects.nonNull(taskCustomFieldFilterVo.getDateTo())) {
            fieldTypes.add(TaskCustomFieldType.DATE);
        }
        return fieldTypes;
    }

    private <T extends Comparable<? super T>> void validateFromIsNotAfterTo(TaskCustomFieldDto taskCustomFieldDto, T from, T to) {
        if (Objects.nonNull(from) && Objects.nonNull(to) && from.compareTo(to) > 0) {
            throw new BusinessException(FROM_AFTER_TO_MESSAGE_KEY, taskCustomFieldDto.getName());
        }
    }
}

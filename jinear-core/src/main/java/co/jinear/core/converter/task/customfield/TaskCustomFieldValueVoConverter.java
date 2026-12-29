package co.jinear.core.converter.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Component
public class TaskCustomFieldValueVoConverter {

    public List<TaskCustomFieldValueVo> mapStillValidValues(List<TaskCustomFieldWithValuesDto> customFieldsWithValues, List<TaskCustomFieldDto> activeCustomFields, Set<String> accountIdsWithProjectAccess) {
        Map<String, Set<String>> activeOptionIdsByActiveFieldId = activeCustomFields.stream()
                .collect(Collectors.toMap(TaskCustomFieldDto::getTaskCustomFieldId, this::mapActiveOptionIds));
        return Optional.ofNullable(customFieldsWithValues)
                .stream()
                .flatMap(Collection::stream)
                .filter(customFieldWithValues -> activeOptionIdsByActiveFieldId.containsKey(retrieveFieldId(customFieldWithValues)))
                .map(customFieldWithValues -> mapField(customFieldWithValues, activeOptionIdsByActiveFieldId.get(retrieveFieldId(customFieldWithValues)), accountIdsWithProjectAccess))
                .filter(this::hasAnyValue)
                .toList();
    }

    private TaskCustomFieldValueVo mapField(TaskCustomFieldWithValuesDto customFieldWithValues, Set<String> activeOptionIds, Set<String> accountIdsWithProjectAccess) {
        List<TaskCustomFieldValueDto> values = customFieldWithValues.getValues();
        TaskCustomFieldValueVo taskCustomFieldValueVo = new TaskCustomFieldValueVo();
        taskCustomFieldValueVo.setTaskCustomFieldId(retrieveFieldId(customFieldWithValues));
        taskCustomFieldValueVo.setTextValue(retrieveFirstValueOrNull(values, TaskCustomFieldValueDto::getTextValue));
        taskCustomFieldValueVo.setNumberValue(retrieveFirstValueOrNull(values, TaskCustomFieldValueDto::getNumberValue));
        taskCustomFieldValueVo.setDateValue(retrieveFirstValueOrNull(values, TaskCustomFieldValueDto::getDateValue));
        taskCustomFieldValueVo.setBooleanValue(retrieveFirstValueOrNull(values, TaskCustomFieldValueDto::getBooleanValue));
        taskCustomFieldValueVo.setOptionIds(mapIds(values, TaskCustomFieldValueDto::getOptionId, activeOptionIds::contains));
        taskCustomFieldValueVo.setAccountIds(mapIds(values, TaskCustomFieldValueDto::getAccountId, accountIdsWithProjectAccess::contains));
        return taskCustomFieldValueVo;
    }

    private Set<String> mapActiveOptionIds(TaskCustomFieldDto taskCustomFieldDto) {
        return Optional.ofNullable(taskCustomFieldDto.getActiveOptions())
                .stream()
                .flatMap(Collection::stream)
                .map(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId)
                .collect(Collectors.toSet());
    }

    private String retrieveFieldId(TaskCustomFieldWithValuesDto customFieldWithValues) {
        return customFieldWithValues.getTaskCustomField().getTaskCustomFieldId();
    }

    private <T> T retrieveFirstValueOrNull(List<TaskCustomFieldValueDto> values, Function<TaskCustomFieldValueDto, T> valueGetter) {
        return values.stream()
                .map(valueGetter)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private List<String> mapIds(List<TaskCustomFieldValueDto> values, Function<TaskCustomFieldValueDto, String> idGetter, Predicate<String> isStillValid) {
        return values.stream()
                .map(idGetter)
                .filter(Objects::nonNull)
                .filter(isStillValid)
                .toList();
    }

    private boolean hasAnyValue(TaskCustomFieldValueVo taskCustomFieldValueVo) {
        return Objects.nonNull(taskCustomFieldValueVo.getTextValue())
                || Objects.nonNull(taskCustomFieldValueVo.getNumberValue())
                || Objects.nonNull(taskCustomFieldValueVo.getDateValue())
                || Objects.nonNull(taskCustomFieldValueVo.getBooleanValue())
                || !taskCustomFieldValueVo.getOptionIds().isEmpty()
                || !taskCustomFieldValueVo.getAccountIds().isEmpty();
    }
}

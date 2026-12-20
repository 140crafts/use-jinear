package co.jinear.core.validator.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.validator.common.ColorValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.CHECKBOX;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.MEMBER;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.NUMBER;
import static co.jinear.core.model.enumtype.task.TaskCustomFieldType.SELECT;

@Component
@RequiredArgsConstructor
public class TaskCustomFieldDefinitionValidator {

    private static final String SETTING_NOT_FOR_TYPE_MESSAGE_KEY = "task.custom-field.setting-not-for-type";
    private static final String DUPLICATE_OPTION_LABEL_MESSAGE_KEY = "task.custom-field.option.label-taken";

    private static final Set<TaskCustomFieldType> TYPES_THAT_ALLOW_MULTIPLE_VALUES = EnumSet.of(SELECT, MEMBER);

    private final ColorValidator colorValidator;

    public void validateSettingsAndOptionsOfNewField(TaskCustomFieldInitializeVo taskCustomFieldInitializeVo) {
        TaskCustomFieldType fieldType = taskCustomFieldInitializeVo.getFieldType();
        List<TaskCustomFieldOptionVo> initialOptions = Optional.ofNullable(taskCustomFieldInitializeVo.getInitialOptions()).orElseGet(List::of);
        validateSettingIsForType(taskCustomFieldInitializeVo.getAllowMultipleValues(), TYPES_THAT_ALLOW_MULTIPLE_VALUES.contains(fieldType), "allowMultipleValues");
        validateSettingsAreAllowedForType(fieldType, taskCustomFieldInitializeVo.getMembersCanAddOptions(), taskCustomFieldInitializeVo.getMaxDecimalPlaces(), taskCustomFieldInitializeVo.getRequired());
        validateSettingIsForType(!initialOptions.isEmpty(), SELECT.equals(fieldType), "initialOptions");
        initialOptions.forEach(this::validateOptionColor);
        validateInitialOptionLabelsAreUniqueIgnoringCase(initialOptions);
        colorValidator.validateHexColorIfPresent(taskCustomFieldInitializeVo.getIconColor());
    }

    public void validateSettingsOfFieldUpdate(TaskCustomFieldDto taskCustomFieldDto, TaskCustomFieldUpdateVo taskCustomFieldUpdateVo) {
        validateSettingsAreAllowedForType(taskCustomFieldDto.getFieldType(), taskCustomFieldUpdateVo.getMembersCanAddOptions(), taskCustomFieldUpdateVo.getMaxDecimalPlaces(), taskCustomFieldUpdateVo.getRequired());
        colorValidator.validateHexColorIfPresent(taskCustomFieldUpdateVo.getIconColor());
    }

    public void validateFieldTypeAcceptsOptions(TaskCustomFieldDto taskCustomFieldDto) {
        validateSettingIsForType(Boolean.TRUE, SELECT.equals(taskCustomFieldDto.getFieldType()), "options");
    }

    public void validateOptionColor(TaskCustomFieldOptionVo taskCustomFieldOptionVo) {
        colorValidator.validateHexColorIfPresent(taskCustomFieldOptionVo.getColor());
    }

    private void validateSettingsAreAllowedForType(TaskCustomFieldType fieldType, Boolean membersCanAddOptions, Integer maxDecimalPlaces, Boolean required) {
        validateSettingIsForType(membersCanAddOptions, SELECT.equals(fieldType), "membersCanAddOptions");
        validateSettingIsForType(Objects.nonNull(maxDecimalPlaces), NUMBER.equals(fieldType), "maxDecimalPlaces");
        validateSettingIsForType(required, !CHECKBOX.equals(fieldType), "required");
    }

    private void validateSettingIsForType(Boolean settingIsUsed, boolean typeAcceptsSetting, String settingName) {
        if (Boolean.TRUE.equals(settingIsUsed) && !typeAcceptsSetting) {
            throw new BusinessException(SETTING_NOT_FOR_TYPE_MESSAGE_KEY, settingName);
        }
    }

    private void validateInitialOptionLabelsAreUniqueIgnoringCase(List<TaskCustomFieldOptionVo> initialOptions) {
        Optional<String> duplicateLabel = initialOptions.stream()
                .map(TaskCustomFieldOptionVo::getLabel)
                .map(String::trim)
                .collect(Collectors.groupingBy(this::lowerCaseLabel, LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .filter(sameLabels -> sameLabels.size() > 1)
                .map(List::getFirst)
                .findFirst();
        if (duplicateLabel.isPresent()) {
            throw new BusinessException(DUPLICATE_OPTION_LABEL_MESSAGE_KEY, duplicateLabel.get());
        }
    }

    private String lowerCaseLabel(String label) {
        return label.toLowerCase(Locale.ROOT);
    }
}

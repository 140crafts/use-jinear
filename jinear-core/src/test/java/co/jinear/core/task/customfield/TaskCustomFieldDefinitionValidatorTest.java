package co.jinear.core.task.customfield;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.task.TaskCustomFieldDefinitionValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskCustomFieldDefinitionValidatorTest {

    private final TaskCustomFieldDefinitionValidator validator = new TaskCustomFieldDefinitionValidator(new ColorValidator());

    private TaskCustomFieldInitializeVo field(TaskCustomFieldType type) {
        TaskCustomFieldInitializeVo field = new TaskCustomFieldInitializeVo();
        field.setName("Field");
        field.setFieldType(type);
        return field;
    }

    private TaskCustomFieldOptionVo option(String label, String color) {
        TaskCustomFieldOptionVo option = new TaskCustomFieldOptionVo();
        option.setLabel(label);
        option.setColor(color);
        return option;
    }

    @Test
    void aFixedSelectWithColoredOptionsIsAccepted() {
        TaskCustomFieldInitializeVo size = field(TaskCustomFieldType.SELECT);
        size.setInitialOptions(List.of(option("S", "FFAA00"), option("M", null), option("L", "")));

        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(size)).doesNotThrowAnyException();
    }

    @Test
    void anOpenMultipleSelectIsAccepted() {
        TaskCustomFieldInitializeVo client = field(TaskCustomFieldType.SELECT);
        client.setAllowMultipleValues(true);
        client.setMembersCanAddOptions(true);

        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(client)).doesNotThrowAnyException();
    }

    @Test
    void multipleValuesAreOnlyForSelectAndMemberFields() {
        TaskCustomFieldInitializeVo text = field(TaskCustomFieldType.TEXT);
        text.setAllowMultipleValues(true);
        TaskCustomFieldInitializeVo people = field(TaskCustomFieldType.MEMBER);
        people.setAllowMultipleValues(true);

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(text)).isInstanceOf(BusinessException.class).hasMessage("task.custom-field.setting-not-for-type");
        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(people)).doesNotThrowAnyException();
    }

    @Test
    void optionsAreOnlyForSelectFields() {
        TaskCustomFieldInitializeVo number = field(TaskCustomFieldType.NUMBER);
        number.setInitialOptions(List.of(option("One", null)));

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(number)).isInstanceOf(BusinessException.class).hasMessage("task.custom-field.setting-not-for-type");
    }

    @Test
    void decimalsAreOnlyForNumberFields() {
        TaskCustomFieldInitializeVo date = field(TaskCustomFieldType.DATE);
        date.setMaxDecimalPlaces(2);

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(date)).isInstanceOf(BusinessException.class).hasMessage("task.custom-field.setting-not-for-type");
    }

    @Test
    void aCheckboxCannotBeRequired() {
        TaskCustomFieldDto checkbox = new TaskCustomFieldDto();
        checkbox.setFieldType(TaskCustomFieldType.CHECKBOX);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setName("Approved");
        update.setRequired(true);

        assertThatThrownBy(() -> validator.validateSettingsOfFieldUpdate(checkbox, update)).isInstanceOf(BusinessException.class).hasMessage("task.custom-field.setting-not-for-type");
    }

    @Test
    void twoOptionsWithTheSameLabelInAnyCaseAreRefused() {
        TaskCustomFieldInitializeVo size = field(TaskCustomFieldType.SELECT);
        size.setInitialOptions(List.of(option("Medium", null), option(" medium ", null)));

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(size))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.label-taken");
    }

    @Test
    void anOptionColorMustBeAHexColor() {
        TaskCustomFieldInitializeVo size = field(TaskCustomFieldType.SELECT);
        size.setInitialOptions(List.of(option("S", "red")));

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(size)).isInstanceOf(BusinessException.class).hasMessage("common.error.invalid-color");
    }
}

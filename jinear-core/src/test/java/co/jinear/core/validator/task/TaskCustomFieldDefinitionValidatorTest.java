package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.validator.common.ColorValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskCustomFieldDefinitionValidatorTest extends BaseTest {

    private static final String SETTING_NOT_FOR_TYPE_MESSAGE = "task.custom-field.setting-not-for-type";

    private TaskCustomFieldDefinitionValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TaskCustomFieldDefinitionValidator(new ColorValidator());
    }

    @Test
    void should_accept_fixed_select_with_colored_options() {
        TaskCustomFieldInitializeVo size = field(TaskCustomFieldType.SELECT);
        size.setInitialOptions(List.of(option("S", "FFAA00"), option("M", null), option("L", "")));

        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(size)).doesNotThrowAnyException();
    }

    @Test
    void should_accept_open_multiple_select() {
        TaskCustomFieldInitializeVo client = field(TaskCustomFieldType.SELECT);
        client.setAllowMultipleValues(true);
        client.setMembersCanAddOptions(true);

        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(client)).doesNotThrowAnyException();
    }

    @Test
    void should_accept_multiple_values_for_member_field_and_refuse_for_text_field() {
        TaskCustomFieldInitializeVo text = field(TaskCustomFieldType.TEXT);
        text.setAllowMultipleValues(true);
        TaskCustomFieldInitializeVo people = field(TaskCustomFieldType.MEMBER);
        people.setAllowMultipleValues(true);

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(text)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(people)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_options_are_given_for_non_select_field() {
        TaskCustomFieldInitializeVo number = field(TaskCustomFieldType.NUMBER);
        number.setInitialOptions(List.of(option("One", null)));

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(number)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
    }

    @Test
    void should_throw_exception_when_decimals_are_given_for_non_number_field() {
        TaskCustomFieldInitializeVo date = field(TaskCustomFieldType.DATE);
        date.setMaxDecimalPlaces(2);

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(date)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
    }

    @Test
    void should_accept_decimals_for_number_field() {
        TaskCustomFieldInitializeVo number = field(TaskCustomFieldType.NUMBER);
        number.setMaxDecimalPlaces(2);

        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(number)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_members_can_add_options_on_non_select_field() {
        TaskCustomFieldInitializeVo text = field(TaskCustomFieldType.TEXT);
        text.setMembersCanAddOptions(true);

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(text)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
    }

    @Test
    void should_throw_exception_when_checkbox_is_required_on_creation() {
        TaskCustomFieldInitializeVo checkbox = field(TaskCustomFieldType.CHECKBOX);
        checkbox.setRequired(true);

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(checkbox)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
    }

    @Test
    void should_throw_exception_when_checkbox_is_required_on_update() {
        TaskCustomFieldDto checkbox = new TaskCustomFieldDto();
        checkbox.setFieldType(TaskCustomFieldType.CHECKBOX);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setName("Approved");
        update.setRequired(true);

        assertThatThrownBy(() -> validator.validateSettingsOfFieldUpdate(checkbox, update)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
    }

    @Test
    void should_accept_required_text_field_on_update() {
        TaskCustomFieldDto text = new TaskCustomFieldDto();
        text.setFieldType(TaskCustomFieldType.TEXT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setName("Note");
        update.setRequired(true);

        assertThatCode(() -> validator.validateSettingsOfFieldUpdate(text, update)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_two_options_have_same_label_in_any_case() {
        TaskCustomFieldInitializeVo size = field(TaskCustomFieldType.SELECT);
        size.setInitialOptions(List.of(option("Medium", null), option(" medium ", null)));

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(size))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.label-taken");
    }

    @Test
    void should_throw_exception_when_option_color_is_not_hex() {
        TaskCustomFieldInitializeVo size = field(TaskCustomFieldType.SELECT);
        size.setInitialOptions(List.of(option("S", "red")));

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(size)).isInstanceOf(BusinessException.class).hasMessage("common.error.invalid-color");
    }

    @Test
    void should_accept_hex_icon_color_and_empty_icon_color_on_creation() {
        TaskCustomFieldInitializeVo withHexIconColor = field(TaskCustomFieldType.TEXT);
        withHexIconColor.setIconColor("2863d9");
        TaskCustomFieldInitializeVo withEmptyIconColor = field(TaskCustomFieldType.TEXT);
        withEmptyIconColor.setIconColor("");

        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(withHexIconColor)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateSettingsAndOptionsOfNewField(withEmptyIconColor)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_icon_color_is_not_hex_on_creation() {
        TaskCustomFieldInitializeVo text = field(TaskCustomFieldType.TEXT);
        text.setIconColor("orange");

        assertThatThrownBy(() -> validator.validateSettingsAndOptionsOfNewField(text)).isInstanceOf(BusinessException.class).hasMessage("common.error.invalid-color");
    }

    @Test
    void should_throw_exception_when_icon_color_is_not_hex_on_update() {
        TaskCustomFieldDto text = new TaskCustomFieldDto();
        text.setFieldType(TaskCustomFieldType.TEXT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setName("Note");
        update.setIconColor("#2863d");

        assertThatThrownBy(() -> validator.validateSettingsOfFieldUpdate(text, update)).isInstanceOf(BusinessException.class).hasMessage("common.error.invalid-color");
    }

    @Test
    void should_accept_hex_icon_color_on_update() {
        TaskCustomFieldDto text = new TaskCustomFieldDto();
        text.setFieldType(TaskCustomFieldType.TEXT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setName("Note");
        update.setIconColor("2863d9");

        assertThatCode(() -> validator.validateSettingsOfFieldUpdate(text, update)).doesNotThrowAnyException();
    }

    @Test
    void should_accept_field_type_select_for_options() {
        TaskCustomFieldDto select = new TaskCustomFieldDto();
        select.setFieldType(TaskCustomFieldType.SELECT);

        assertThatCode(() -> validator.validateFieldTypeAcceptsOptions(select)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_field_type_does_not_accept_options() {
        TaskCustomFieldDto text = new TaskCustomFieldDto();
        text.setFieldType(TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> validator.validateFieldTypeAcceptsOptions(text)).isInstanceOf(BusinessException.class).hasMessage(SETTING_NOT_FOR_TYPE_MESSAGE);
    }

    @Test
    void should_validate_single_option_color() {
        TaskCustomFieldOptionVo valid = option("S", "00FF00");
        TaskCustomFieldOptionVo invalid = option("S", "00FF0");

        assertThatCode(() -> validator.validateOptionColor(valid)).doesNotThrowAnyException();
        assertThatThrownBy(() -> validator.validateOptionColor(invalid)).isInstanceOf(BusinessException.class).hasMessage("common.error.invalid-color");
    }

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
}

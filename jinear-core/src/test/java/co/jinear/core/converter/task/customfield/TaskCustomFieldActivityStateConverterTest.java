package co.jinear.core.converter.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldActivityStateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldActivityValueVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldActivityStateConverterTest extends BaseTest {

    private TaskCustomFieldActivityStateConverter converter;

    @BeforeEach
    void setUp() {
        converter = new TaskCustomFieldActivityStateConverter(JsonMapper.builder().build());
    }

    @Test
    void should_map_state_with_option_label_of_value() {
        TaskCustomFieldDto size = field("size", "Size", TaskCustomFieldType.SELECT);
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId("size-m");
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setLabel("M");
        value.setOption(option);
        TaskDto taskDto = taskWith(size, value);

        TaskCustomFieldActivityStateVo state = converter.mapStateOfFieldOnTask(size, taskDto);

        assertThat(state).isEqualTo(new TaskCustomFieldActivityStateVo("Size", TaskCustomFieldType.SELECT, List.of(new TaskCustomFieldActivityValueVo("size-m", "M"))));
    }

    @Test
    void should_map_state_with_username_of_member_value() {
        TaskCustomFieldDto reviewers = field("reviewers", "Reviewers", TaskCustomFieldType.MEMBER);
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId("account-1");
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setUsername("alice");
        value.setAccount(account);
        TaskDto taskDto = taskWith(reviewers, value);

        TaskCustomFieldActivityStateVo state = converter.mapStateOfFieldOnTask(reviewers, taskDto);

        assertThat(state.getValues()).containsExactly(new TaskCustomFieldActivityValueVo("account-1", "alice"));
    }

    @Test
    void should_map_state_with_plain_labels_of_number_date_checkbox_and_text_values() {
        TaskCustomFieldDto number = field("points", "Points", TaskCustomFieldType.NUMBER);
        TaskCustomFieldValueDto numberValue = new TaskCustomFieldValueDto();
        numberValue.setNumberValue(new BigDecimal("300.500"));
        TaskCustomFieldDto date = field("deadline", "Deadline", TaskCustomFieldType.DATE);
        TaskCustomFieldValueDto dateValue = new TaskCustomFieldValueDto();
        dateValue.setDateValue(LocalDate.of(2026, 12, 1));
        TaskCustomFieldDto checkbox = field("approved", "Approved", TaskCustomFieldType.CHECKBOX);
        TaskCustomFieldValueDto checkboxValue = new TaskCustomFieldValueDto();
        checkboxValue.setBooleanValue(false);
        TaskCustomFieldDto text = field("client", "Client", TaskCustomFieldType.TEXT);
        TaskCustomFieldValueDto textValue = new TaskCustomFieldValueDto();
        textValue.setTextValue("Acme");
        TaskDto taskDto = new TaskDto();
        taskDto.setCustomFieldsWithValues(List.of(
                withValues(number, numberValue),
                withValues(date, dateValue),
                withValues(checkbox, checkboxValue),
                withValues(text, textValue)));

        TaskCustomFieldActivityStateVo numberState = converter.mapStateOfFieldOnTask(number, taskDto);
        TaskCustomFieldActivityStateVo dateState = converter.mapStateOfFieldOnTask(date, taskDto);
        TaskCustomFieldActivityStateVo checkboxState = converter.mapStateOfFieldOnTask(checkbox, taskDto);
        TaskCustomFieldActivityStateVo textState = converter.mapStateOfFieldOnTask(text, taskDto);

        assertThat(numberState.getValues()).containsExactly(new TaskCustomFieldActivityValueVo(null, "300.5"));
        assertThat(dateState.getValues()).containsExactly(new TaskCustomFieldActivityValueVo(null, "2026-12-01"));
        assertThat(checkboxState.getValues()).containsExactly(new TaskCustomFieldActivityValueVo(null, "false"));
        assertThat(textState.getValues()).containsExactly(new TaskCustomFieldActivityValueVo(null, "Acme"));
    }

    @Test
    void should_map_empty_state_when_task_has_no_values_of_field() {
        TaskCustomFieldDto size = field("size", "Size", TaskCustomFieldType.SELECT);
        TaskDto taskWithoutValues = new TaskDto();
        TaskDto taskWithOtherField = taskWith(field("other", "Other", TaskCustomFieldType.TEXT), new TaskCustomFieldValueDto());

        TaskCustomFieldActivityStateVo withoutValues = converter.mapStateOfFieldOnTask(size, taskWithoutValues);
        TaskCustomFieldActivityStateVo withOtherField = converter.mapStateOfFieldOnTask(size, taskWithOtherField);

        assertThat(withoutValues.getValues()).isEmpty();
        assertThat(withOtherField.getValues()).isEmpty();
    }

    @Test
    void should_write_state_as_json() {
        TaskCustomFieldActivityStateVo state = new TaskCustomFieldActivityStateVo("Size", TaskCustomFieldType.SELECT, List.of(new TaskCustomFieldActivityValueVo("size-m", "M")));

        String json = converter.writeAsJson(state);

        assertThat(json).isEqualTo("{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[{\"optionIdOrAccountId\":\"size-m\",\"label\":\"M\"}]}");
    }

    private TaskCustomFieldDto field(String fieldId, String name, TaskCustomFieldType type) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setName(name);
        field.setFieldType(type);
        return field;
    }

    private TaskCustomFieldWithValuesDto withValues(TaskCustomFieldDto field, TaskCustomFieldValueDto... values) {
        TaskCustomFieldWithValuesDto withValues = new TaskCustomFieldWithValuesDto();
        withValues.setTaskCustomField(field);
        withValues.setValues(List.of(values));
        return withValues;
    }

    private TaskDto taskWith(TaskCustomFieldDto field, TaskCustomFieldValueDto... values) {
        TaskDto taskDto = new TaskDto();
        taskDto.setCustomFieldsWithValues(List.of(withValues(field, values)));
        return taskDto;
    }
}

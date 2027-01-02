package co.jinear.core.converter.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldValueVoConverterTest extends BaseTest {

    private final TaskCustomFieldValueVoConverter taskCustomFieldValueVoConverter = new TaskCustomFieldValueVoConverter();

    @Test
    void should_map_value_of_each_scalar_type() {
        LocalDate date = LocalDate.parse("2026-12-29");
        List<TaskCustomFieldWithValuesDto> fields = List.of(
                buildFieldWithValues("text", value -> value.setTextValue("Acme")),
                buildFieldWithValues("number", value -> value.setNumberValue(BigDecimal.TEN)),
                buildFieldWithValues("date", value -> value.setDateValue(date)),
                buildFieldWithValues("checkbox", value -> value.setBooleanValue(false)));
        List<TaskCustomFieldDto> activeFields = List.of(buildField("text"), buildField("number"), buildField("date"), buildField("checkbox"));

        List<TaskCustomFieldValueVo> result = taskCustomFieldValueVoConverter.mapStillValidValues(fields, activeFields, Set.of());

        assertThat(result).extracting(TaskCustomFieldValueVo::getTaskCustomFieldId).containsExactly("text", "number", "date", "checkbox");
        assertThat(result.get(0).getTextValue()).isEqualTo("Acme");
        assertThat(result.get(1).getNumberValue()).isEqualTo(BigDecimal.TEN);
        assertThat(result.get(2).getDateValue()).isEqualTo(date);
        assertThat(result.get(3).getBooleanValue()).isFalse();
    }

    @Test
    void should_keep_only_active_options_and_accounts_with_project_access() {
        List<TaskCustomFieldWithValuesDto> fields = List.of(
                buildFieldWithValues("tags", value -> value.setOptionId("active"), value -> value.setOptionId("deleted")),
                buildFieldWithValues("reviewers", value -> value.setAccountId("member"), value -> value.setAccountId("left")));

        List<TaskCustomFieldValueVo> result = taskCustomFieldValueVoConverter.mapStillValidValues(fields, List.of(buildField("tags", "active"), buildField("reviewers")), Set.of("member"));

        assertThat(result.get(0).getOptionIds()).containsExactly("active");
        assertThat(result.get(1).getAccountIds()).containsExactly("member");
    }

    @Test
    void should_leave_out_fields_that_are_not_active_or_have_no_valid_value_left() {
        List<TaskCustomFieldWithValuesDto> fields = List.of(
                buildFieldWithValues("deleted-field", value -> value.setTextValue("Acme")),
                buildFieldWithValues("tags", value -> value.setOptionId("deleted")));

        List<TaskCustomFieldValueVo> result = taskCustomFieldValueVoConverter.mapStillValidValues(fields, List.of(buildField("tags", "active")), Set.of());

        assertThat(result).isEmpty();
    }

    @Test
    void should_return_empty_list_when_task_has_no_custom_fields() {
        assertThat(taskCustomFieldValueVoConverter.mapStillValidValues(null, List.of(), Set.of())).isEmpty();
    }

    @SafeVarargs
    private TaskCustomFieldWithValuesDto buildFieldWithValues(String fieldId, Consumer<TaskCustomFieldValueDto>... valueSetters) {
        List<TaskCustomFieldValueDto> values = Arrays.stream(valueSetters)
                .map(this::buildValue)
                .toList();
        TaskCustomFieldWithValuesDto fieldWithValues = new TaskCustomFieldWithValuesDto();
        fieldWithValues.setTaskCustomField(buildField(fieldId));
        fieldWithValues.setValues(values);
        return fieldWithValues;
    }

    private TaskCustomFieldValueDto buildValue(Consumer<TaskCustomFieldValueDto> valueSetter) {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        valueSetter.accept(value);
        return value;
    }

    private TaskCustomFieldDto buildField(String fieldId, String... activeOptionIds) {
        List<TaskCustomFieldOptionDto> activeOptions = Arrays.stream(activeOptionIds)
                .map(this::buildOption)
                .toList();
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setActiveOptions(activeOptions);
        return field;
    }

    private TaskCustomFieldOptionDto buildOption(String optionId) {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId(optionId);
        return option;
    }
}

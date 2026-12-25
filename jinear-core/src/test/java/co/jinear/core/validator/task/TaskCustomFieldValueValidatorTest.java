package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskCustomFieldValueValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private TaskCustomFieldValueValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TaskCustomFieldValueValidator(projectMemberRetrieveService);
    }

    private TaskCustomFieldDto field(String fieldId, TaskCustomFieldType type) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setWorkspaceId(WORKSPACE_ID);
        field.setName(fieldId);
        field.setFieldType(type);
        field.setAllowMultipleValues(false);
        field.setRequired(false);
        field.setActiveOptions(List.of());
        return field;
    }

    private TaskCustomFieldOptionDto option(String optionId) {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId(optionId);
        option.setLabel(optionId);
        return option;
    }

    private TaskCustomFieldValueVo value(String fieldId) {
        TaskCustomFieldValueVo value = new TaskCustomFieldValueVo();
        value.setTaskCustomFieldId(fieldId);
        return value;
    }

    private TaskDto task(String projectId) {
        TaskDto task = new TaskDto();
        task.setWorkspaceId(WORKSPACE_ID);
        task.setProjectId(projectId);
        return task;
    }

    private void assertRefusedWith(Runnable validation, String messageKey) {
        assertThatThrownBy(validation::run)
                .isInstanceOf(BusinessException.class)
                .hasMessage(messageKey);
    }

    @Test
    void should_accept_text_value() {
        TaskCustomFieldValueVo value = value("client");
        value.setTextValue("  Acme  ");

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_text_is_blank() {
        TaskCustomFieldValueVo value = value("client");
        value.setTextValue("   ");

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, PROJECT_ID), "task.custom-field.value.missing");
    }

    @Test
    void should_throw_exception_when_text_is_longer_than_limit() {
        TaskCustomFieldValueVo value = value("client");
        value.setTextValue("a".repeat(TaskCustomFieldValueValidator.MAX_TEXT_VALUE_LENGTH + 1));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, PROJECT_ID), "task.custom-field.value.text-too-long");
    }

    @Test
    void should_throw_exception_when_value_is_of_another_type() {
        TaskCustomFieldValueVo value = value("points");
        value.setTextValue("5");

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("points", TaskCustomFieldType.NUMBER), value, PROJECT_ID), "task.custom-field.value.not-for-type");
    }

    @Test
    void should_throw_exception_when_two_kinds_of_value_are_given() {
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(BigDecimal.ONE);
        value.setBooleanValue(true);

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("points", TaskCustomFieldType.NUMBER), value, PROJECT_ID), "task.custom-field.value.not-for-type");
    }

    @Test
    void should_throw_exception_when_number_has_more_decimals_than_field_allows() {
        TaskCustomFieldDto points = field("points", TaskCustomFieldType.NUMBER);
        points.setMaxDecimalPlaces(1);
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(new BigDecimal("2.25"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(points, value, PROJECT_ID), "task.custom-field.value.too-many-decimal-places");
    }

    @Test
    void should_accept_number_when_extra_decimals_are_trailing_zeros() {
        TaskCustomFieldDto points = field("points", TaskCustomFieldType.NUMBER);
        points.setMaxDecimalPlaces(0);
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(new BigDecimal("300.000"));

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(points, value, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_whole_number_has_too_many_digits() {
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(new BigDecimal("1".repeat(TaskCustomFieldValueValidator.MAX_DIGITS_OF_NUMBER_VALUE + 1)));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("points", TaskCustomFieldType.NUMBER), value, PROJECT_ID), "task.custom-field.value.too-many-digits");
    }

    @Test
    void should_throw_exception_when_decimals_push_number_over_digit_limit() {
        TaskCustomFieldDto price = field("price", TaskCustomFieldType.NUMBER);
        price.setMaxDecimalPlaces(6);
        TaskCustomFieldValueVo value = value("price");
        value.setNumberValue(new BigDecimal("1234567890.123456"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(price, value, PROJECT_ID), "task.custom-field.value.too-many-digits");
    }

    @Test
    void should_accept_number_with_digits_at_limit() {
        TaskCustomFieldDto price = field("price", TaskCustomFieldType.NUMBER);
        price.setMaxDecimalPlaces(6);
        TaskCustomFieldValueVo value = value("price");
        value.setNumberValue(new BigDecimal("-123456789.123456000"));

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(price, value, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void should_accept_active_option_of_field() {
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setActiveOptions(List.of(option("size-m"), option("size-l")));
        TaskCustomFieldValueVo value = value("size");
        value.setOptionIds(List.of("size-m"));

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(size, value, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_option_is_not_active_in_field() {
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setActiveOptions(List.of(option("size-m")));
        TaskCustomFieldValueVo value = value("size");
        value.setOptionIds(List.of("deleted-option"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(size, value, PROJECT_ID), "task.custom-field.value.option-not-active-in-field");
    }

    @Test
    void should_throw_exception_when_single_select_gets_two_options() {
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setActiveOptions(List.of(option("size-m"), option("size-l")));
        TaskCustomFieldValueVo value = value("size");
        value.setOptionIds(List.of("size-m", "size-l"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(size, value, PROJECT_ID), "task.custom-field.value.single-value-only");
    }

    @Test
    void should_throw_exception_when_same_option_is_given_twice() {
        TaskCustomFieldDto labels = field("labels", TaskCustomFieldType.SELECT);
        labels.setAllowMultipleValues(true);
        labels.setActiveOptions(List.of(option("label-a")));
        TaskCustomFieldValueVo value = value("labels");
        value.setOptionIds(List.of("label-a", "label-a"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(labels, value, PROJECT_ID), "task.custom-field.value.duplicate-id");
    }

    @Test
    void should_throw_exception_when_account_is_not_member_of_task_project() {
        TaskCustomFieldDto people = field("people", TaskCustomFieldType.MEMBER);
        people.setAllowMultipleValues(true);
        TaskCustomFieldValueVo value = value("people");
        value.setAccountIds(List.of("account-1", "outsider"));
        Mockito.when(projectMemberRetrieveService.isAllProjectMember(List.of("account-1", "outsider"), PROJECT_ID)).thenReturn(false);

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(people, value, PROJECT_ID), "task.custom-field.value.not-project-member");
    }

    @Test
    void should_accept_date_and_checkbox_values() {
        TaskCustomFieldValueVo date = value("deadline");
        date.setDateValue(LocalDate.of(2026, 12, 1));
        TaskCustomFieldValueVo checkbox = value("approved");
        checkbox.setBooleanValue(false);

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(field("deadline", TaskCustomFieldType.DATE), date, PROJECT_ID)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(field("approved", TaskCustomFieldType.CHECKBOX), checkbox, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_field_belongs_to_another_project() {
        TaskCustomFieldDto otherProjectField = field("other", TaskCustomFieldType.TEXT);
        otherProjectField.setProjectId("project-2");

        assertRefusedWith(() -> validator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(otherProjectField, task(PROJECT_ID)), "task.custom-field.not-available-in-task-project");
    }

    @Test
    void should_accept_workspace_field_on_every_project_of_workspace() {
        TaskCustomFieldDto workspaceField = field("client", TaskCustomFieldType.TEXT);

        assertThatCode(() -> validator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(workspaceField, task("project-2"))).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_clearing_required_field() {
        TaskCustomFieldDto client = field("client", TaskCustomFieldType.TEXT);
        client.setRequired(true);

        assertRefusedWith(() -> validator.validateFieldIsNotRequiredBeforeClear(client), "task.custom-field.value.required-cannot-clear");
    }

    @Test
    void should_throw_exception_when_new_task_lacks_value_of_required_field() {
        TaskCustomFieldDto client = field("client", TaskCustomFieldType.TEXT);
        client.setRequired(true);
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setRequired(true);
        TaskCustomFieldDto notes = field("notes", TaskCustomFieldType.TEXT);
        TaskCustomFieldValueVo notesValue = value("notes");
        notesValue.setTextValue("later");

        assertThatThrownBy(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(client, size, notes), List.of(notesValue), PROJECT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.required-missing")
                .extracting(exception -> ((BusinessException) exception).getArguments())
                .isEqualTo(new Object[]{"client, size"});
    }

    @Test
    void should_throw_exception_when_new_task_sends_field_of_another_project() {
        TaskCustomFieldValueVo unknown = value("field-of-project-2");
        unknown.setTextValue("value");

        assertRefusedWith(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(field("client", TaskCustomFieldType.TEXT)), List.of(unknown), PROJECT_ID), "task.custom-field.not-available-in-task-project");
    }

    @Test
    void should_throw_exception_when_new_task_sends_same_field_twice() {
        TaskCustomFieldValueVo first = value("client");
        first.setTextValue("Acme");
        TaskCustomFieldValueVo second = value("client");
        second.setTextValue("Globex");

        assertRefusedWith(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(field("client", TaskCustomFieldType.TEXT)), List.of(first, second), PROJECT_ID), "task.custom-field.value.duplicate-field");
    }

    @Test
    void should_accept_member_value_when_all_accounts_are_project_members() {
        TaskCustomFieldDto people = field("people", TaskCustomFieldType.MEMBER);
        people.setAllowMultipleValues(true);
        TaskCustomFieldValueVo value = value("people");
        value.setAccountIds(List.of("account-1", "account-2"));
        Mockito.when(projectMemberRetrieveService.isAllProjectMember(List.of("account-1", "account-2"), PROJECT_ID)).thenReturn(true);

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(people, value, PROJECT_ID)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_no_value_is_given() {
        TaskCustomFieldValueVo value = value("client");

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, PROJECT_ID), "task.custom-field.value.missing");
    }

    @Test
    void should_throw_exception_when_field_belongs_to_another_workspace() {
        TaskCustomFieldDto otherWorkspaceField = field("other", TaskCustomFieldType.TEXT);
        otherWorkspaceField.setWorkspaceId("workspace-2");

        assertRefusedWith(() -> validator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(otherWorkspaceField, task(PROJECT_ID)), "task.custom-field.not-available-in-task-project");
    }

    @Test
    void should_accept_project_field_of_task_project() {
        TaskCustomFieldDto projectField = field("own", TaskCustomFieldType.TEXT);
        projectField.setProjectId(PROJECT_ID);

        assertThatCode(() -> validator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskProject(projectField, task(PROJECT_ID))).doesNotThrowAnyException();
    }

    @Test
    void should_accept_clearing_optional_field() {
        TaskCustomFieldDto client = field("client", TaskCustomFieldType.TEXT);

        assertThatCode(() -> validator.validateFieldIsNotRequiredBeforeClear(client)).doesNotThrowAnyException();
    }

    @Test
    void should_accept_new_task_when_required_fields_have_values() {
        TaskCustomFieldDto client = field("client", TaskCustomFieldType.TEXT);
        client.setRequired(true);
        TaskCustomFieldValueVo clientValue = value("client");
        clientValue.setTextValue("Acme");

        assertThatCode(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(client), List.of(clientValue), PROJECT_ID)).doesNotThrowAnyException();
    }
}

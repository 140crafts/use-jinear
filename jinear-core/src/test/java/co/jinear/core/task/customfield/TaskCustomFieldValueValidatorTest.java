package co.jinear.core.task.customfield;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskCustomFieldValueValidatorTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";

    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskCustomFieldValueValidator validator = new TaskCustomFieldValueValidator(teamMemberRetrieveService);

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

    private TaskDto task(String teamId) {
        TaskDto task = new TaskDto();
        task.setWorkspaceId(WORKSPACE_ID);
        task.setTeamId(teamId);
        return task;
    }

    private void assertRefusedWith(Runnable validation, String messageKey) {
        assertThatThrownBy(validation::run)
                .isInstanceOf(BusinessException.class)
                .hasMessage(messageKey);
    }

    @Test
    void aTextValueIsAccepted() {
        TaskCustomFieldValueVo value = value("client");
        value.setTextValue("  Acme  ");

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, TEAM_ID)).doesNotThrowAnyException();
    }

    @Test
    void aBlankTextCountsAsNoValue() {
        TaskCustomFieldValueVo value = value("client");
        value.setTextValue("   ");

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, TEAM_ID), "task.custom-field.value.missing");
    }

    @Test
    void aTextLongerThanTheLimitIsRefused() {
        TaskCustomFieldValueVo value = value("client");
        value.setTextValue("a".repeat(TaskCustomFieldValueValidator.MAX_TEXT_VALUE_LENGTH + 1));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("client", TaskCustomFieldType.TEXT), value, TEAM_ID), "task.custom-field.value.text-too-long");
    }

    @Test
    void theValueOfAnotherTypeIsRefused() {
        TaskCustomFieldValueVo value = value("points");
        value.setTextValue("5");

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("points", TaskCustomFieldType.NUMBER), value, TEAM_ID), "task.custom-field.value.not-for-type");
    }

    @Test
    void twoKindsOfValueAreRefused() {
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(BigDecimal.ONE);
        value.setBooleanValue(true);

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("points", TaskCustomFieldType.NUMBER), value, TEAM_ID), "task.custom-field.value.not-for-type");
    }

    @Test
    void aNumberWithMoreDecimalsThanTheFieldAllowsIsRefused() {
        TaskCustomFieldDto points = field("points", TaskCustomFieldType.NUMBER);
        points.setMaxDecimalPlaces(1);
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(new BigDecimal("2.25"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(points, value, TEAM_ID), "task.custom-field.value.too-many-decimal-places");
    }

    @Test
    void trailingZerosDoNotCountAsDecimals() {
        TaskCustomFieldDto points = field("points", TaskCustomFieldType.NUMBER);
        points.setMaxDecimalPlaces(0);
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(new BigDecimal("300.000"));

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(points, value, TEAM_ID)).doesNotThrowAnyException();
    }

    @Test
    void aWholeNumberWithMoreDigitsThanABrowserKeepsIsRefused() {
        TaskCustomFieldValueVo value = value("points");
        value.setNumberValue(new BigDecimal("1".repeat(TaskCustomFieldValueValidator.MAX_DIGITS_OF_NUMBER_VALUE + 1)));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(field("points", TaskCustomFieldType.NUMBER), value, TEAM_ID), "task.custom-field.value.too-many-digits");
    }

    @Test
    void decimalsCountTowardTheDigitLimit() {
        TaskCustomFieldDto price = field("price", TaskCustomFieldType.NUMBER);
        price.setMaxDecimalPlaces(6);
        TaskCustomFieldValueVo value = value("price");
        value.setNumberValue(new BigDecimal("1234567890.123456"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(price, value, TEAM_ID), "task.custom-field.value.too-many-digits");
    }

    @Test
    void aNumberWithAsManyDigitsAsABrowserKeepsIsAccepted() {
        TaskCustomFieldDto price = field("price", TaskCustomFieldType.NUMBER);
        price.setMaxDecimalPlaces(6);
        TaskCustomFieldValueVo value = value("price");
        value.setNumberValue(new BigDecimal("-123456789.123456000"));

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(price, value, TEAM_ID)).doesNotThrowAnyException();
    }

    @Test
    void anOptionOfTheFieldIsAccepted() {
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setActiveOptions(List.of(option("size-m"), option("size-l")));
        TaskCustomFieldValueVo value = value("size");
        value.setOptionIds(List.of("size-m"));

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(size, value, TEAM_ID)).doesNotThrowAnyException();
    }

    @Test
    void anOptionThatIsNotActiveInTheFieldIsRefused() {
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setActiveOptions(List.of(option("size-m")));
        TaskCustomFieldValueVo value = value("size");
        value.setOptionIds(List.of("deleted-option"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(size, value, TEAM_ID), "task.custom-field.value.option-not-active-in-field");
    }

    @Test
    void aSingleSelectTakesOneOptionOnly() {
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setActiveOptions(List.of(option("size-m"), option("size-l")));
        TaskCustomFieldValueVo value = value("size");
        value.setOptionIds(List.of("size-m", "size-l"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(size, value, TEAM_ID), "task.custom-field.value.single-value-only");
    }

    @Test
    void theSameOptionTwiceIsRefused() {
        TaskCustomFieldDto labels = field("labels", TaskCustomFieldType.SELECT);
        labels.setAllowMultipleValues(true);
        labels.setActiveOptions(List.of(option("label-a")));
        TaskCustomFieldValueVo value = value("labels");
        value.setOptionIds(List.of("label-a", "label-a"));

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(labels, value, TEAM_ID), "task.custom-field.value.duplicate-id");
    }

    @Test
    void aMemberValueMustBeAMemberOfTheTaskTeam() {
        TaskCustomFieldDto people = field("people", TaskCustomFieldType.MEMBER);
        people.setAllowMultipleValues(true);
        TaskCustomFieldValueVo value = value("people");
        value.setAccountIds(List.of("account-1", "outsider"));
        Mockito.when(teamMemberRetrieveService.isAllTeamMember(List.of("account-1", "outsider"), TEAM_ID)).thenReturn(false);

        assertRefusedWith(() -> validator.validateValueAgainstFieldTypeAndSettings(people, value, TEAM_ID), "task.custom-field.value.not-team-member");
    }

    @Test
    void aDateAndACheckboxNeedOnlyTheirValue() {
        TaskCustomFieldValueVo date = value("deadline");
        date.setDateValue(LocalDate.of(2026, 12, 1));
        TaskCustomFieldValueVo checkbox = value("approved");
        checkbox.setBooleanValue(false);

        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(field("deadline", TaskCustomFieldType.DATE), date, TEAM_ID)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateValueAgainstFieldTypeAndSettings(field("approved", TaskCustomFieldType.CHECKBOX), checkbox, TEAM_ID)).doesNotThrowAnyException();
    }

    @Test
    void aFieldOfAnotherTeamIsNotAvailableOnTheTask() {
        TaskCustomFieldDto otherTeamField = field("other", TaskCustomFieldType.TEXT);
        otherTeamField.setTeamId("team-2");

        assertRefusedWith(() -> validator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskTeam(otherTeamField, task(TEAM_ID)), "task.custom-field.not-available-in-task-team");
    }

    @Test
    void aWorkspaceFieldIsAvailableOnEveryTeamOfTheWorkspace() {
        TaskCustomFieldDto workspaceField = field("client", TaskCustomFieldType.TEXT);

        assertThatCode(() -> validator.validateFieldIsInTaskWorkspaceAndIsWorkspaceFieldOrFieldOfTaskTeam(workspaceField, task("team-2"))).doesNotThrowAnyException();
    }

    @Test
    void aRequiredFieldCannotBeCleared() {
        TaskCustomFieldDto client = field("client", TaskCustomFieldType.TEXT);
        client.setRequired(true);

        assertRefusedWith(() -> validator.validateFieldIsNotRequiredBeforeClear(client), "task.custom-field.value.required-cannot-clear");
    }

    @Test
    void aNewTaskNeedsAValueForEachRequiredField() {
        TaskCustomFieldDto client = field("client", TaskCustomFieldType.TEXT);
        client.setRequired(true);
        TaskCustomFieldDto size = field("size", TaskCustomFieldType.SELECT);
        size.setRequired(true);
        TaskCustomFieldDto notes = field("notes", TaskCustomFieldType.TEXT);
        TaskCustomFieldValueVo notesValue = value("notes");
        notesValue.setTextValue("later");

        assertThatThrownBy(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(client, size, notes), List.of(notesValue), TEAM_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.required-missing")
                .extracting(exception -> ((BusinessException) exception).getArguments())
                .isEqualTo(new Object[]{"client, size"});
    }

    @Test
    void aNewTaskCannotSendAFieldOfAnotherTeam() {
        TaskCustomFieldValueVo unknown = value("field-of-team-2");
        unknown.setTextValue("value");

        assertRefusedWith(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(field("client", TaskCustomFieldType.TEXT)), List.of(unknown), TEAM_ID), "task.custom-field.not-available-in-task-team");
    }

    @Test
    void aNewTaskCannotSendTheSameFieldTwice() {
        TaskCustomFieldValueVo first = value("client");
        first.setTextValue("Acme");
        TaskCustomFieldValueVo second = value("client");
        second.setTextValue("Globex");

        assertRefusedWith(() -> validator.validateValuesAndRequiredFieldsOfNewTask(List.of(field("client", TaskCustomFieldType.TEXT)), List.of(first, second), TEAM_ID), "task.custom-field.value.duplicate-field");
    }
}

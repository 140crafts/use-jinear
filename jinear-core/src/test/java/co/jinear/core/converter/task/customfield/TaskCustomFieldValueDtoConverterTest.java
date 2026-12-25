package co.jinear.core.converter.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldValueDtoConverterTest extends BaseTest {

    private static final Date SAME_MILLISECOND = new Date();

    @Mock
    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;

    private TaskCustomFieldValueDtoConverter converter;

    private TaskCustomField reviewers;

    @BeforeEach
    void setUp() {
        converter = new TaskCustomFieldValueDtoConverterImpl(
                Mappers.getMapper(TaskCustomFieldDtoConverter.class),
                plainAccountProfileDtoConverter
        );
        reviewers = field("reviewers", TaskCustomFieldType.MEMBER, 0, null);
    }

    @Test
    void should_map_value_with_all_fields() {
        TaskCustomField sizeField = field("size", TaskCustomFieldType.SELECT, 0, null);
        TaskCustomFieldOption option = new TaskCustomFieldOption();
        option.setTaskCustomFieldOptionId("size-m");
        option.setTaskCustomFieldId("size");
        option.setLabel("M");
        option.setColor("FFAA00");
        option.setOrder(1);
        TaskCustomFieldValue value = new TaskCustomFieldValue();
        value.setTaskCustomFieldValueId("value-1");
        value.setTaskId("task-1");
        value.setTaskCustomFieldId("size");
        value.setTextValue("text");
        value.setNumberValue(new BigDecimal("2.5"));
        value.setDateValue(LocalDate.of(2026, 12, 1));
        value.setBooleanValue(true);
        value.setOptionId("size-m");
        value.setAccountId("account-1");
        value.setOption(option);
        value.setTaskCustomField(sizeField);

        TaskCustomFieldValueDto dto = converter.map(value);

        assertThat(dto.getTaskCustomFieldValueId()).isEqualTo("value-1");
        assertThat(dto.getTaskId()).isEqualTo("task-1");
        assertThat(dto.getTaskCustomFieldId()).isEqualTo("size");
        assertThat(dto.getTextValue()).isEqualTo("text");
        assertThat(dto.getNumberValue()).isEqualByComparingTo("2.5");
        assertThat(dto.getDateValue()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(dto.getBooleanValue()).isTrue();
        assertThat(dto.getOptionId()).isEqualTo("size-m");
        assertThat(dto.getAccountId()).isEqualTo("account-1");
        assertThat(dto.getOption().getLabel()).isEqualTo("M");
        assertThat(dto.getOption().getColor()).isEqualTo("FFAA00");
        assertThat(dto.getOption().getOrder()).isEqualTo(1);
    }

    @Test
    void should_map_field_with_its_values() {
        TaskCustomFieldValue value = memberValue("account-1", "alice");
        TaskCustomFieldWithValuesDto dto = converter.mapFieldWithItsValues(reviewers, List.of(value));

        assertThat(dto.getTaskCustomField().getTaskCustomFieldId()).isEqualTo("reviewers");
        assertThat(dto.getTaskCustomField().getFieldType()).isEqualTo(TaskCustomFieldType.MEMBER);
        assertThat(dto.getValues()).extracting(TaskCustomFieldValueDto::getAccountId).containsExactly("account-1");
    }

    @Test
    void should_return_null_when_active_values_are_null() {
        List<TaskCustomFieldWithValuesDto> grouped = converter.groupActiveValuesByFieldInDisplayOrder(null);

        assertThat(grouped).isNull();
    }

    @Test
    void should_order_workspace_fields_before_project_fields_then_by_order() {
        TaskCustomField projectField = field("project-field", TaskCustomFieldType.MEMBER, 0, "project-1");
        TaskCustomField workspaceSecond = field("workspace-second", TaskCustomFieldType.MEMBER, 2, null);
        TaskCustomField workspaceFirst = field("workspace-first", TaskCustomFieldType.MEMBER, 1, null);
        Set<TaskCustomFieldValue> values = new LinkedHashSet<>(List.of(
                valueOfField(projectField, "account-1"),
                valueOfField(workspaceSecond, "account-1"),
                valueOfField(workspaceFirst, "account-1")));

        List<TaskCustomFieldWithValuesDto> grouped = converter.groupActiveValuesByFieldInDisplayOrder(values);

        assertThat(grouped)
                .extracting(fieldWithValues -> fieldWithValues.getTaskCustomField().getTaskCustomFieldId())
                .containsExactly("workspace-first", "workspace-second", "project-field");
    }

    @Test
    void should_leave_out_values_of_removed_fields_and_fields_of_unknown_type() {
        TaskCustomField removedField = field("removed", TaskCustomFieldType.MEMBER, 0, null);
        removedField.setPassiveId("passive-1");
        TaskCustomField unknownTypeField = field("unknown", null, 1, null);
        Set<TaskCustomFieldValue> values = new LinkedHashSet<>(List.of(
                valueOfField(removedField, "account-1"),
                valueOfField(unknownTypeField, "account-1"),
                valueOfField(reviewers, "account-1")));

        List<TaskCustomFieldWithValuesDto> grouped = converter.groupActiveValuesByFieldInDisplayOrder(values);

        assertThat(grouped)
                .extracting(fieldWithValues -> fieldWithValues.getTaskCustomField().getTaskCustomFieldId())
                .containsExactly("reviewers");
    }

    @Test
    void should_order_select_values_by_option_order() {
        TaskCustomField labels = field("labels", TaskCustomFieldType.SELECT, 0, null);
        TaskCustomFieldValue second = optionValue(labels, "label-b", 2);
        TaskCustomFieldValue first = optionValue(labels, "label-a", 1);
        List<TaskCustomFieldWithValuesDto> grouped = converter.groupActiveValuesByFieldInDisplayOrder(new LinkedHashSet<>(List.of(second, first)));

        assertThat(grouped.getFirst().getValues()).extracting(TaskCustomFieldValueDto::getOptionId).containsExactly("label-a", "label-b");
    }

    @Test
    void should_order_members_saved_in_same_millisecond_by_username_whatever_the_creation_order() {
        TaskCustomFieldValue bob = memberValue("account-1", "bob");
        TaskCustomFieldValue alice = memberValue("account-2", "alice");

        assertThat(accountIdsInDisplayOrder(bob, alice)).containsExactly("account-2", "account-1");
        assertThat(accountIdsInDisplayOrder(alice, bob)).containsExactly("account-2", "account-1");
    }

    @Test
    void should_put_member_without_account_row_last_in_account_id_order() {
        TaskCustomFieldValue alice = memberValue("account-3", "alice");
        TaskCustomFieldValue removedB = memberValue("account-2", null);
        TaskCustomFieldValue removedA = memberValue("account-1", null);
        removedA.setAccount(null);

        assertThat(accountIdsInDisplayOrder(removedB, alice, removedA)).containsExactly("account-3", "account-1", "account-2");
    }

    private TaskCustomField field(String fieldId, TaskCustomFieldType type, int order, String projectId) {
        TaskCustomField taskCustomField = new TaskCustomField();
        taskCustomField.setTaskCustomFieldId(fieldId);
        taskCustomField.setFieldType(type);
        taskCustomField.setOrder(order);
        taskCustomField.setProjectId(projectId);
        return taskCustomField;
    }

    private TaskCustomFieldValue valueOfField(TaskCustomField taskCustomField, String accountId) {
        TaskCustomFieldValue taskCustomFieldValue = new TaskCustomFieldValue();
        taskCustomFieldValue.setTaskCustomFieldId(taskCustomField.getTaskCustomFieldId());
        taskCustomFieldValue.setTaskCustomField(taskCustomField);
        taskCustomFieldValue.setAccountId(accountId);
        taskCustomFieldValue.setCreatedDate(SAME_MILLISECOND);
        return taskCustomFieldValue;
    }

    private TaskCustomFieldValue optionValue(TaskCustomField taskCustomField, String optionId, int optionOrder) {
        TaskCustomFieldOption option = new TaskCustomFieldOption();
        option.setTaskCustomFieldOptionId(optionId);
        option.setTaskCustomFieldId(taskCustomField.getTaskCustomFieldId());
        option.setOrder(optionOrder);
        TaskCustomFieldValue taskCustomFieldValue = new TaskCustomFieldValue();
        taskCustomFieldValue.setTaskCustomFieldId(taskCustomField.getTaskCustomFieldId());
        taskCustomFieldValue.setTaskCustomField(taskCustomField);
        taskCustomFieldValue.setOptionId(optionId);
        taskCustomFieldValue.setOption(option);
        return taskCustomFieldValue;
    }

    private TaskCustomFieldValue memberValue(String accountId, String username) {
        Username usernameOfAccount = new Username();
        usernameOfAccount.setUsername(username);
        Account account = new Account();
        account.setUsername(usernameOfAccount);
        TaskCustomFieldValue taskCustomFieldValue = valueOfField(reviewers, accountId);
        taskCustomFieldValue.setAccount(account);
        return taskCustomFieldValue;
    }

    private List<String> accountIdsInDisplayOrder(TaskCustomFieldValue... valuesInCreationOrder) {
        List<TaskCustomFieldWithValuesDto> fieldsWithValues = converter.groupActiveValuesByFieldInDisplayOrder(new LinkedHashSet<>(List.of(valuesInCreationOrder)));
        return fieldsWithValues.getFirst().getValues().stream()
                .map(TaskCustomFieldValueDto::getAccountId)
                .toList();
    }
}

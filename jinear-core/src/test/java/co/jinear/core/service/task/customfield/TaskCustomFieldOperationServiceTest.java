package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverterImpl;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverterImpl;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.mapstruct.factory.Mappers;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Import({
        TaskCustomFieldRetrieveService.class,
        TaskCustomFieldOptionRetrieveService.class,
        TaskCustomFieldOperationService.class,
        TaskCustomFieldOptionOperationService.class,
        TaskCustomFieldValueOperationService.class,
        PassiveService.class,
        TaskCustomFieldDtoConverterImpl.class
})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_custom_field_operation_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_custom_field_operation_revert.sql")
class TaskCustomFieldOperationServiceTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-cfo-workspace";
    private static final String PROJECT_ID = "jpa-cfo-project";
    private static final String OTHER_PROJECT_ID = "jpa-cfo-project-2";
    private static final String TASK_ID = "jpa-cfo-task";
    private static final String ACCOUNT_ID = "jpa-cfo-account";

    @Autowired
    private TaskCustomFieldOperationService taskCustomFieldOperationService;

    @Autowired
    private TaskCustomFieldOptionOperationService taskCustomFieldOptionOperationService;

    @Autowired
    private TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;

    @Autowired
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    @Autowired
    private TaskCustomFieldDtoConverter taskCustomFieldDtoConverter;

    private TaskCustomFieldValueDtoConverter taskCustomFieldValueDtoConverter;

    @BeforeEach
    void setUp() {
        taskCustomFieldValueDtoConverter = new TaskCustomFieldValueDtoConverterImpl(taskCustomFieldDtoConverter, Mappers.getMapper(PlainAccountProfileDtoConverter.class));
        List<?> checkConstraintNames = testEntityManager.getEntityManager()
                .createNativeQuery("select constraint_name from information_schema.table_constraints where table_name = 'task_custom_field' and constraint_type = 'CHECK'")
                .getResultList();
        checkConstraintNames.forEach(this::dropConstraint);
    }

    private List<TaskCustomFieldWithValuesDto> customFieldsWithValuesReadThroughTheTask() {
        testEntityManager.flush();
        testEntityManager.clear();
        Task task = testEntityManager.find(Task.class, TASK_ID);
        return taskCustomFieldValueDtoConverter.groupActiveValuesByFieldInDisplayOrder(task.getActiveCustomFieldValues());
    }

    private List<TaskCustomFieldValueDto> valuesOfField(List<TaskCustomFieldWithValuesDto> customFieldsWithValues, TaskCustomFieldDto field) {
        return customFieldsWithValues.stream()
                .filter(fieldWithValues -> fieldWithValues.getTaskCustomField().getTaskCustomFieldId().equals(field.getTaskCustomFieldId()))
                .map(TaskCustomFieldWithValuesDto::getValues)
                .findFirst()
                .orElseThrow();
    }

    private void dropConstraint(Object constraintName) {
        testEntityManager.getEntityManager()
                .createNativeQuery("alter table task_custom_field drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private TaskCustomFieldDto field(String projectId, String name, TaskCustomFieldType type, TaskCustomFieldOptionVo... options) {
        TaskCustomFieldInitializeVo field = new TaskCustomFieldInitializeVo();
        field.setWorkspaceId(WORKSPACE_ID);
        field.setProjectId(projectId);
        field.setName(name);
        field.setFieldType(type);
        field.setInitialOptions(List.of(options));
        return taskCustomFieldOperationService.initializeFieldWithOptions(field);
    }

    private TaskCustomFieldOptionVo option(String label) {
        TaskCustomFieldOptionVo option = new TaskCustomFieldOptionVo();
        option.setLabel(label);
        return option;
    }

    private TaskCustomFieldValueVo options(String taskCustomFieldId, String... optionIds) {
        TaskCustomFieldValueVo value = new TaskCustomFieldValueVo();
        value.setTaskCustomFieldId(taskCustomFieldId);
        value.setOptionIds(List.of(optionIds));
        return value;
    }

    private TaskCustomFieldValueVo text(String taskCustomFieldId, String text) {
        TaskCustomFieldValueVo value = new TaskCustomFieldValueVo();
        value.setTaskCustomFieldId(taskCustomFieldId);
        value.setTextValue(text);
        return value;
    }

    private String optionId(TaskCustomFieldDto field, String label) {
        return field.getActiveOptions().stream()
                .filter(option -> option.getLabel().equals(label))
                .map(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void should_throw_exception_when_project_field_takes_name_of_workspace_field_in_any_case() {
        field(null, "Client", TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> field(PROJECT_ID, " client ", TaskCustomFieldType.TEXT))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.name-taken");
    }

    @Test
    void should_throw_exception_when_workspace_field_takes_name_of_project_field() {
        field(PROJECT_ID, "Story Point", TaskCustomFieldType.NUMBER);

        assertThatThrownBy(() -> field(null, "STORY POINT", TaskCustomFieldType.NUMBER))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.name-taken");
    }

    @Test
    void should_accept_same_field_name_in_two_projects() {
        field(PROJECT_ID, "Severity", TaskCustomFieldType.SELECT);

        assertThatCode(() -> field(OTHER_PROJECT_ID, "Severity", TaskCustomFieldType.SELECT)).doesNotThrowAnyException();
    }

    @Test
    void should_keep_field_name_when_settings_change() {
        TaskCustomFieldDto client = field(PROJECT_ID, "Client", TaskCustomFieldType.SELECT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setTaskCustomFieldId(client.getTaskCustomFieldId());
        update.setName("Client");
        update.setMembersCanAddOptions(true);

        TaskCustomFieldDto updated = taskCustomFieldOperationService.updateNameAndSettings(update);

        assertThat(updated.getMembersCanAddOptions()).isTrue();
        assertThat(updated.getRequired()).isFalse();
    }

    @Test
    void should_throw_exception_when_scope_has_max_field_count() {
        for (int index = 0; index < TaskCustomFieldOperationService.MAX_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE; index++) {
            field(PROJECT_ID, "Field " + index, TaskCustomFieldType.TEXT);
        }

        assertThatThrownBy(() -> field(PROJECT_ID, "One more", TaskCustomFieldType.TEXT))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.max-count-exceeded");
        assertThatCode(() -> field(OTHER_PROJECT_ID, "One more", TaskCustomFieldType.TEXT)).doesNotThrowAnyException();
    }

    @Test
    void should_retrieve_workspace_fields_first_then_project_fields_with_their_options() {
        field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"), option("L"));
        field(null, "Client", TaskCustomFieldType.TEXT);
        field(OTHER_PROJECT_ID, "Other project field", TaskCustomFieldType.TEXT);

        List<TaskCustomFieldDto> workspaceAndProjectFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID);

        assertThat(workspaceAndProjectFieldsCombined).extracting(TaskCustomFieldDto::getName).containsExactly("Client", "Size");
        assertThat(workspaceAndProjectFieldsCombined.get(1).getActiveOptions()).extracting(TaskCustomFieldOptionDto::getLabel).containsExactly("S", "M", "L");
        assertThat(workspaceAndProjectFieldsCombined.get(1).getActiveOptions()).extracting(TaskCustomFieldOptionDto::getOrder).containsExactly(0, 1, 2);
    }

    @Test
    void should_leave_out_field_with_type_from_a_later_release() {
        field(PROJECT_ID, "Known", TaskCustomFieldType.TEXT);
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into task_custom_field (task_custom_field_id, idate, workspace_id, project_id, name, field_type, \"order\", allow_multiple_values, members_can_add_options, required, show_on_card) values ('field-from-later', current_timestamp, ?, ?, 'Later', 99, 1, false, false, false, false)")
                .setParameter(1, WORKSPACE_ID)
                .setParameter(2, PROJECT_ID)
                .executeUpdate();

        List<TaskCustomFieldDto> workspaceAndProjectFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID);

        assertThat(workspaceAndProjectFieldsCombined).extracting(TaskCustomFieldDto::getName).containsExactly("Known");
    }

    @Test
    void should_hide_values_and_renumber_other_fields_when_field_is_removed() {
        TaskCustomFieldDto first = field(PROJECT_ID, "First", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto second = field(PROJECT_ID, "Second", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(first.getTaskCustomFieldId(), "value"), ACCOUNT_ID);

        taskCustomFieldOperationService.removeFieldAndItsValues(first.getTaskCustomFieldId(), ACCOUNT_ID);

        List<TaskCustomFieldDto> workspaceAndProjectFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID);
        assertThat(workspaceAndProjectFieldsCombined).extracting(TaskCustomFieldDto::getTaskCustomFieldId).containsExactly(second.getTaskCustomFieldId());
        assertThat(workspaceAndProjectFieldsCombined.getFirst().getOrder()).isZero();
        assertThat(customFieldsWithValuesReadThroughTheTask()).isEmpty();
    }

    @Test
    void should_keep_deleted_option_on_task_but_leave_it_out_of_field() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));
        String medium = optionId(size, "M");
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(size.getTaskCustomFieldId(), medium), ACCOUNT_ID);

        taskCustomFieldOptionOperationService.removeOptionKeepingTaskValues(medium, ACCOUNT_ID);

        TaskCustomFieldDto sizeAfterDelete = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(size.getTaskCustomFieldId());
        assertThat(sizeAfterDelete.getActiveOptions()).extracting(TaskCustomFieldOptionDto::getLabel).containsExactly("S");
        List<TaskCustomFieldValueDto> values = valuesOfField(customFieldsWithValuesReadThroughTheTask(), size);
        assertThat(values).extracting(TaskCustomFieldValueDto::getOptionId).containsExactly(medium);
        assertThat(values.getFirst().getOption().getLabel()).isEqualTo("M");
        assertThat(values.getFirst().getOption().getPassiveId()).isNotNull();
    }

    @Test
    void should_read_task_values_with_field_details_and_workspace_fields_first() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));
        TaskCustomFieldDto client = field(null, "Client", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(size.getTaskCustomFieldId(), optionId(size, "M")), ACCOUNT_ID);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(client.getTaskCustomFieldId(), "Acme"), ACCOUNT_ID);

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();

        assertThat(customFieldsWithValues)
                .extracting(TaskCustomFieldWithValuesDto::getTaskCustomField)
                .extracting(TaskCustomFieldDto::getName, TaskCustomFieldDto::getFieldType, TaskCustomFieldDto::getProjectId)
                .containsExactly(
                        tuple("Client", TaskCustomFieldType.TEXT, null),
                        tuple("Size", TaskCustomFieldType.SELECT, PROJECT_ID));
        assertThat(valuesOfField(customFieldsWithValues, client))
                .extracting(TaskCustomFieldValueDto::getTaskId, TaskCustomFieldValueDto::getTaskCustomFieldId, TaskCustomFieldValueDto::getTextValue)
                .containsExactly(tuple(TASK_ID, client.getTaskCustomFieldId(), "Acme"));
        assertThat(valuesOfField(customFieldsWithValues, size)).extracting(value -> value.getOption().getLabel()).containsExactly("M");
    }

    @Test
    void should_order_multiple_select_values_by_option_order_and_not_by_pick_order() {
        TaskCustomFieldInitializeVo labelsField = new TaskCustomFieldInitializeVo();
        labelsField.setWorkspaceId(WORKSPACE_ID);
        labelsField.setProjectId(PROJECT_ID);
        labelsField.setName("Labels");
        labelsField.setFieldType(TaskCustomFieldType.SELECT);
        labelsField.setAllowMultipleValues(true);
        labelsField.setInitialOptions(List.of(option("A"), option("B"), option("C")));
        TaskCustomFieldDto labels = taskCustomFieldOperationService.initializeFieldWithOptions(labelsField);

        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(labels.getTaskCustomFieldId(), optionId(labels, "C"), optionId(labels, "A")), ACCOUNT_ID);

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();
        assertThat(customFieldsWithValues).hasSize(1);
        assertThat(valuesOfField(customFieldsWithValues, labels)).extracting(value -> value.getOption().getLabel()).containsExactly("A", "C");
    }

    @Test
    void should_get_option_of_value_when_read_right_after_write_in_same_session() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(size.getTaskCustomFieldId(), optionId(size, "M")), ACCOUNT_ID);

        Task task = testEntityManager.find(Task.class, TASK_ID);
        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = taskCustomFieldValueDtoConverter.groupActiveValuesByFieldInDisplayOrder(task.getActiveCustomFieldValues());

        assertThat(valuesOfField(customFieldsWithValues, size)).extracting(value -> value.getOption().getLabel()).containsExactly("M");
    }

    @Test
    void should_leave_out_active_value_of_deleted_field() {
        TaskCustomFieldDto kept = field(PROJECT_ID, "Kept", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto deleted = field(PROJECT_ID, "Deleted", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(kept.getTaskCustomFieldId(), "kept"), ACCOUNT_ID);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(deleted.getTaskCustomFieldId(), "hidden"), ACCOUNT_ID);
        testEntityManager.getEntityManager()
                .createNativeQuery("update task_custom_field set passive_id = 'passive-of-field-only' where task_custom_field_id = ?")
                .setParameter(1, deleted.getTaskCustomFieldId())
                .executeUpdate();

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();

        assertThat(customFieldsWithValues).extracting(TaskCustomFieldWithValuesDto::getTaskCustomField).extracting(TaskCustomFieldDto::getName).containsExactly("Kept");
    }

    @Test
    void should_leave_out_value_of_field_with_type_from_a_later_release() {
        TaskCustomFieldDto known = field(PROJECT_ID, "Known", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(known.getTaskCustomFieldId(), "kept"), ACCOUNT_ID);
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into task_custom_field (task_custom_field_id, idate, workspace_id, project_id, name, field_type, \"order\", allow_multiple_values, members_can_add_options, required, show_on_card) values ('field-from-later', current_timestamp, ?, ?, 'Later', 99, 1, false, false, false, false)")
                .setParameter(1, WORKSPACE_ID)
                .setParameter(2, PROJECT_ID)
                .executeUpdate();
        testEntityManager.getEntityManager()
                .createNativeQuery("insert into task_custom_field_value (task_custom_field_value_id, idate, task_id, task_custom_field_id, text_value) values ('value-from-later', current_timestamp, ?, 'field-from-later', 'hidden')")
                .setParameter(1, TASK_ID)
                .executeUpdate();

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();

        assertThat(customFieldsWithValues).extracting(TaskCustomFieldWithValuesDto::getTaskCustomField).extracting(TaskCustomFieldDto::getName).containsExactly("Known");
    }

    @Test
    void should_throw_exception_when_option_label_is_taken_in_any_case() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("Medium"));

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.initializeOption(size.getTaskCustomFieldId(), option("MEDIUM")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.label-taken");
    }

    @Test
    void should_leave_only_new_values_when_value_is_replaced() {
        TaskCustomFieldDto labels = field(PROJECT_ID, "Labels", TaskCustomFieldType.SELECT, option("A"), option("B"), option("C"));
        TaskCustomFieldDto client = field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(labels.getTaskCustomFieldId(), optionId(labels, "A"), optionId(labels, "B")), ACCOUNT_ID);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(client.getTaskCustomFieldId(), "  Acme  "), ACCOUNT_ID);

        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(labels.getTaskCustomFieldId(), optionId(labels, "C")), ACCOUNT_ID);

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();
        assertThat(customFieldsWithValues).extracting(TaskCustomFieldWithValuesDto::getTaskCustomField).extracting(TaskCustomFieldDto::getTaskCustomFieldId)
                .containsExactly(labels.getTaskCustomFieldId(), client.getTaskCustomFieldId());
        assertThat(valuesOfField(customFieldsWithValues, labels)).extracting(TaskCustomFieldValueDto::getOptionId).containsExactly(optionId(labels, "C"));
        assertThat(valuesOfField(customFieldsWithValues, client)).extracting(TaskCustomFieldValueDto::getTextValue).containsExactly("Acme");
    }

    @Test
    void should_throw_exception_when_reorder_list_does_not_name_every_field_once() {
        TaskCustomFieldDto first = field(PROJECT_ID, "First", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto second = field(PROJECT_ID, "Second", TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID, List.of(second.getTaskCustomFieldId())))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.reorder-list-mismatch");

        taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID, List.of(second.getTaskCustomFieldId(), first.getTaskCustomFieldId()));

        assertThat(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID))
                .extracting(TaskCustomFieldDto::getName)
                .containsExactly("Second", "First");
    }

    @Test
    void should_trim_name_and_description_and_default_flags_when_field_is_initialized() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setName("  Estimate  ");
        vo.setDescription("   ");
        vo.setFieldType(TaskCustomFieldType.NUMBER);

        TaskCustomFieldDto created = taskCustomFieldOperationService.initializeFieldWithOptions(vo);

        assertThat(created.getName()).isEqualTo("Estimate");
        assertThat(created.getDescription()).isNull();
        assertThat(created.getMaxDecimalPlaces()).isZero();
        assertThat(created.getAllowMultipleValues()).isFalse();
        assertThat(created.getMembersCanAddOptions()).isFalse();
        assertThat(created.getRequired()).isFalse();
        assertThat(created.getShowOnCard()).isFalse();
        assertThat(created.getOrder()).isZero();
    }

    @Test
    void should_save_icon_and_icon_color_when_field_is_initialized() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setName("Client");
        vo.setFieldType(TaskCustomFieldType.TEXT);
        vo.setIcon(AppIconEnumType.BRIEFCASE);
        vo.setIconColor("2863d9");

        TaskCustomFieldDto created = taskCustomFieldOperationService.initializeFieldWithOptions(vo);

        assertThat(created.getIcon()).isEqualTo(AppIconEnumType.BRIEFCASE);
        assertThat(created.getIconColor()).isEqualTo("2863d9");
    }

    @Test
    void should_leave_icon_null_and_save_empty_icon_color_as_null_when_field_is_initialized() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setName("Client");
        vo.setFieldType(TaskCustomFieldType.TEXT);
        vo.setIconColor("");

        TaskCustomFieldDto created = taskCustomFieldOperationService.initializeFieldWithOptions(vo);

        assertThat(created.getIcon()).isNull();
        assertThat(created.getIconColor()).isNull();
    }

    @Test
    void should_change_icon_and_icon_color_when_field_is_updated() {
        TaskCustomFieldDto client = field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setTaskCustomFieldId(client.getTaskCustomFieldId());
        update.setName("Client");
        update.setIcon(AppIconEnumType.BUILDING);
        update.setIconColor("d9453b");

        TaskCustomFieldDto updated = taskCustomFieldOperationService.updateNameAndSettings(update);

        assertThat(updated.getIcon()).isEqualTo(AppIconEnumType.BUILDING);
        assertThat(updated.getIconColor()).isEqualTo("d9453b");
    }

    @Test
    void should_clear_icon_and_icon_color_when_update_has_none() {
        TaskCustomFieldDto client = field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT);
        TaskCustomFieldUpdateVo updateWithIconAndIconColor = new TaskCustomFieldUpdateVo();
        updateWithIconAndIconColor.setTaskCustomFieldId(client.getTaskCustomFieldId());
        updateWithIconAndIconColor.setName("Client");
        updateWithIconAndIconColor.setIcon(AppIconEnumType.BUILDING);
        updateWithIconAndIconColor.setIconColor("d9453b");
        taskCustomFieldOperationService.updateNameAndSettings(updateWithIconAndIconColor);
        TaskCustomFieldUpdateVo updateWithoutIconAndIconColor = new TaskCustomFieldUpdateVo();
        updateWithoutIconAndIconColor.setTaskCustomFieldId(client.getTaskCustomFieldId());
        updateWithoutIconAndIconColor.setName("Client");
        updateWithoutIconAndIconColor.setIconColor("");

        TaskCustomFieldDto updated = taskCustomFieldOperationService.updateNameAndSettings(updateWithoutIconAndIconColor);

        assertThat(updated.getIcon()).isNull();
        assertThat(updated.getIconColor()).isNull();
    }

    @Test
    void should_give_max_decimal_places_only_to_number_field() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setName("Text");
        vo.setFieldType(TaskCustomFieldType.TEXT);
        vo.setMaxDecimalPlaces(3);
        TaskCustomFieldInitializeVo numberVo = new TaskCustomFieldInitializeVo();
        numberVo.setWorkspaceId(WORKSPACE_ID);
        numberVo.setName("Number");
        numberVo.setFieldType(TaskCustomFieldType.NUMBER);
        numberVo.setMaxDecimalPlaces(3);

        TaskCustomFieldDto text = taskCustomFieldOperationService.initializeFieldWithOptions(vo);
        TaskCustomFieldDto number = taskCustomFieldOperationService.initializeFieldWithOptions(numberVo);

        assertThat(text.getMaxDecimalPlaces()).isNull();
        assertThat(number.getMaxDecimalPlaces()).isEqualTo(3);
    }

    @Test
    void should_give_next_order_to_each_new_field_of_scope() {
        TaskCustomFieldDto first = field(PROJECT_ID, "First", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto second = field(PROJECT_ID, "Second", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto workspaceField = field(null, "Workspace", TaskCustomFieldType.TEXT);

        assertThat(first.getOrder()).isZero();
        assertThat(second.getOrder()).isEqualTo(1);
        assertThat(workspaceField.getOrder()).isZero();
    }

    @Test
    void should_update_name_description_and_settings_of_field() {
        TaskCustomFieldDto estimate = field(PROJECT_ID, "Estimate", TaskCustomFieldType.NUMBER);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setTaskCustomFieldId(estimate.getTaskCustomFieldId());
        update.setName("  Points  ");
        update.setDescription("  Story points  ");
        update.setMaxDecimalPlaces(2);
        update.setRequired(true);
        update.setShowOnCard(true);
        update.setMembersCanAddOptions(true);

        TaskCustomFieldDto updated = taskCustomFieldOperationService.updateNameAndSettings(update);

        assertThat(updated.getName()).isEqualTo("Points");
        assertThat(updated.getDescription()).isEqualTo("Story points");
        assertThat(updated.getMaxDecimalPlaces()).isEqualTo(2);
        assertThat(updated.getRequired()).isTrue();
        assertThat(updated.getShowOnCard()).isTrue();
        assertThat(updated.getMembersCanAddOptions()).isTrue();
    }

    @Test
    void should_throw_exception_when_update_takes_name_of_another_field() {
        field(PROJECT_ID, "Taken", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto other = field(PROJECT_ID, "Other", TaskCustomFieldType.TEXT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setTaskCustomFieldId(other.getTaskCustomFieldId());
        update.setName("taken");

        assertThatThrownBy(() -> taskCustomFieldOperationService.updateNameAndSettings(update))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.name-taken");
    }

    @Test
    void should_throw_not_found_when_updating_removed_field() {
        TaskCustomFieldDto removed = field(PROJECT_ID, "Removed", TaskCustomFieldType.TEXT);
        taskCustomFieldOperationService.removeFieldAndItsValues(removed.getTaskCustomFieldId(), ACCOUNT_ID);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setTaskCustomFieldId(removed.getTaskCustomFieldId());
        update.setName("Again");

        assertThatThrownBy(() -> taskCustomFieldOperationService.updateNameAndSettings(update))
                .isInstanceOf(co.jinear.core.exception.NotFoundException.class);
    }

    @Test
    void should_accept_name_of_removed_field_again() {
        TaskCustomFieldDto removed = field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT);
        taskCustomFieldOperationService.removeFieldAndItsValues(removed.getTaskCustomFieldId(), ACCOUNT_ID);

        assertThatCode(() -> field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT)).doesNotThrowAnyException();
    }

    @Test
    void should_renumber_options_and_keep_label_free_after_option_is_removed() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"), option("L"));
        taskCustomFieldOptionOperationService.removeOptionKeepingTaskValues(optionId(size, "M"), ACCOUNT_ID);

        TaskCustomFieldDto afterRemove = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(size.getTaskCustomFieldId());
        taskCustomFieldOptionOperationService.initializeOption(size.getTaskCustomFieldId(), option("M"));

        assertThat(afterRemove.getActiveOptions())
                .extracting(TaskCustomFieldOptionDto::getLabel, TaskCustomFieldOptionDto::getOrder)
                .containsExactly(tuple("S", 0), tuple("L", 1));
        TaskCustomFieldDto afterAdd = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(size.getTaskCustomFieldId());
        assertThat(afterAdd.getActiveOptions()).extracting(TaskCustomFieldOptionDto::getLabel).containsExactly("S", "L", "M");
    }

    @Test
    void should_reorder_options_of_field() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"), option("L"));

        taskCustomFieldOptionOperationService.reorderOptionsOfField(size.getTaskCustomFieldId(), List.of(optionId(size, "L"), optionId(size, "S"), optionId(size, "M")));

        TaskCustomFieldDto reordered = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(size.getTaskCustomFieldId());
        assertThat(reordered.getActiveOptions()).extracting(TaskCustomFieldOptionDto::getLabel).containsExactly("L", "S", "M");
    }

    @Test
    void should_throw_exception_when_option_reorder_list_misses_an_option() {
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.reorderOptionsOfField(size.getTaskCustomFieldId(), List.of(optionId(size, "S"))))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.reorder-list-mismatch");
    }

    @Test
    void should_clear_values_of_task_field_and_keep_other_fields() {
        TaskCustomFieldDto client = field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto notes = field(PROJECT_ID, "Notes", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(client.getTaskCustomFieldId(), "Acme"), ACCOUNT_ID);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(notes.getTaskCustomFieldId(), "later"), ACCOUNT_ID);

        taskCustomFieldValueOperationService.clearValuesOfTaskField(TASK_ID, client.getTaskCustomFieldId(), ACCOUNT_ID);

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();
        assertThat(customFieldsWithValues).extracting(TaskCustomFieldWithValuesDto::getTaskCustomField).extracting(TaskCustomFieldDto::getName).containsExactly("Notes");
    }

    @Test
    void should_initialize_values_of_new_task() {
        TaskCustomFieldDto client = field(PROJECT_ID, "Client", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto size = field(PROJECT_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));

        taskCustomFieldValueOperationService.initializeValuesOfNewTask(TASK_ID, List.of(text(client.getTaskCustomFieldId(), "Acme"), options(size.getTaskCustomFieldId(), optionId(size, "M"))));

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();
        assertThat(valuesOfField(customFieldsWithValues, client)).extracting(TaskCustomFieldValueDto::getTextValue).containsExactly("Acme");
        assertThat(valuesOfField(customFieldsWithValues, size)).extracting(value -> value.getOption().getLabel()).containsExactly("M");
    }

    @Test
    void should_renumber_workspace_fields_without_touching_project_fields_when_workspace_field_is_removed() {
        TaskCustomFieldDto workspaceFirst = field(null, "Workspace first", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto workspaceSecond = field(null, "Workspace second", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto projectField = field(PROJECT_ID, "Project field", TaskCustomFieldType.TEXT);

        taskCustomFieldOperationService.removeFieldAndItsValues(workspaceFirst.getTaskCustomFieldId(), ACCOUNT_ID);

        assertThat(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID))
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId, TaskCustomFieldDto::getOrder)
                .containsExactly(tuple(workspaceSecond.getTaskCustomFieldId(), 0));
        assertThat(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(projectField.getTaskCustomFieldId()).getOrder()).isZero();
    }

    @Test
    void should_throw_exception_when_reorder_list_has_duplicate_field_id() {
        TaskCustomFieldDto first = field(PROJECT_ID, "First", TaskCustomFieldType.TEXT);
        field(PROJECT_ID, "Second", TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID, List.of(first.getTaskCustomFieldId(), first.getTaskCustomFieldId())))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.reorder-list-mismatch");
    }

    @Test
    void should_throw_exception_when_reorder_list_has_field_of_another_scope() {
        field(PROJECT_ID, "First", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto otherScope = field(OTHER_PROJECT_ID, "Other", TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID, List.of(otherScope.getTaskCustomFieldId())))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.reorder-list-mismatch");
    }
}

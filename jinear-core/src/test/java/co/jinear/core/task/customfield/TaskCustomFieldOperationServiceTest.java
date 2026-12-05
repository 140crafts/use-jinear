package co.jinear.core.task.customfield;

import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverterImpl;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverterImpl;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.repository.task.TaskCustomFieldOptionRepository;
import co.jinear.core.repository.task.TaskCustomFieldRepository;
import co.jinear.core.repository.task.TaskCustomFieldValueRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOperationService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOptionOperationService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOptionRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldValueOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EntityScan(basePackages = "co.jinear.core.model.entity")
@EnableJpaRepositories(basePackageClasses = TaskCustomFieldRepository.class,
        includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
                TaskCustomFieldRepository.class,
                TaskCustomFieldOptionRepository.class,
                TaskCustomFieldValueRepository.class
        }))
@Import({
        TaskCustomFieldRetrieveService.class,
        TaskCustomFieldOptionRetrieveService.class,
        TaskCustomFieldOperationService.class,
        TaskCustomFieldOptionOperationService.class,
        TaskCustomFieldValueOperationService.class,
        TaskCustomFieldDtoConverterImpl.class,
        TaskCustomFieldValueDtoConverterImpl.class,
        TaskCustomFieldOperationServiceTest.Mocks.class
})
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.globally_quoted_identifiers=true",
        "spring.liquibase.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:task-custom-field;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class TaskCustomFieldOperationServiceTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String OTHER_TEAM_ID = "team-2";
    private static final String TASK_ID = "task-1";
    private static final String ACCOUNT_ID = "account-1";

    @TestConfiguration
    static class Mocks {

        @Bean
        PassiveService passiveService() {
            PassiveService passiveService = Mockito.mock(PassiveService.class);
            Mockito.when(passiveService.createUserActionPassive(ArgumentMatchers.anyString())).thenReturn("passive-1");
            return passiveService;
        }

        @Bean
        PlainAccountProfileDtoConverter plainAccountProfileDtoConverter() {
            return Mockito.mock(PlainAccountProfileDtoConverter.class);
        }
    }

    @Autowired
    private TaskCustomFieldOperationService taskCustomFieldOperationService;

    @Autowired
    private TaskCustomFieldOptionOperationService taskCustomFieldOptionOperationService;

    @Autowired
    private TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;

    @Autowired
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    @Autowired
    private TaskCustomFieldValueDtoConverter taskCustomFieldValueDtoConverter;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void prepareTheSchemaAsLiquibaseCreatesIt() {
        List<?> checkConstraintNames = entityManager.getEntityManager()
                .createNativeQuery("select constraint_name from information_schema.table_constraints where table_name = 'task_custom_field' and constraint_type = 'CHECK'")
                .getResultList();
        checkConstraintNames.forEach(this::dropConstraint);
        entityManager.getEntityManager()
                .createNativeQuery("insert into task (task_id, idate) values (?, current_timestamp)")
                .setParameter(1, TASK_ID)
                .executeUpdate();
    }

    private List<TaskCustomFieldWithValuesDto> customFieldsWithValuesReadThroughTheTask() {
        entityManager.flush();
        entityManager.clear();
        Task task = entityManager.find(Task.class, TASK_ID);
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
        entityManager.getEntityManager()
                .createNativeQuery("alter table task_custom_field drop constraint \"" + constraintName + "\"")
                .executeUpdate();
    }

    private TaskCustomFieldDto field(String teamId, String name, TaskCustomFieldType type, TaskCustomFieldOptionVo... options) {
        TaskCustomFieldInitializeVo field = new TaskCustomFieldInitializeVo();
        field.setWorkspaceId(WORKSPACE_ID);
        field.setTeamId(teamId);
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
    void aTeamFieldCannotTakeTheNameOfAWorkspaceFieldInAnyCase() {
        field(null, "Client", TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> field(TEAM_ID, " client ", TaskCustomFieldType.TEXT))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.name-taken");
    }

    @Test
    void aWorkspaceFieldCannotTakeTheNameOfATeamField() {
        field(TEAM_ID, "Story Point", TaskCustomFieldType.NUMBER);

        assertThatThrownBy(() -> field(null, "STORY POINT", TaskCustomFieldType.NUMBER))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.name-taken");
    }

    @Test
    void twoTeamsCanEachHaveAFieldWithTheSameName() {
        field(TEAM_ID, "Severity", TaskCustomFieldType.SELECT);

        assertThatCode(() -> field(OTHER_TEAM_ID, "Severity", TaskCustomFieldType.SELECT)).doesNotThrowAnyException();
    }

    @Test
    void aFieldCanKeepItsNameWhenItsSettingsChange() {
        TaskCustomFieldDto client = field(TEAM_ID, "Client", TaskCustomFieldType.SELECT);
        TaskCustomFieldUpdateVo update = new TaskCustomFieldUpdateVo();
        update.setTaskCustomFieldId(client.getTaskCustomFieldId());
        update.setName("Client");
        update.setMembersCanAddOptions(true);

        TaskCustomFieldDto updated = taskCustomFieldOperationService.updateNameAndSettings(update);

        assertThat(updated.getMembersCanAddOptions()).isTrue();
        assertThat(updated.getRequired()).isFalse();
    }

    @Test
    void aScopeTakesFiftyFieldsAtMost() {
        for (int index = 0; index < TaskCustomFieldOperationService.MAX_FIELD_COUNT_OF_WORKSPACE_OR_TEAM_SCOPE; index++) {
            field(TEAM_ID, "Field " + index, TaskCustomFieldType.TEXT);
        }

        assertThatThrownBy(() -> field(TEAM_ID, "One more", TaskCustomFieldType.TEXT))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.max-count-exceeded");
        assertThatCode(() -> field(OTHER_TEAM_ID, "One more", TaskCustomFieldType.TEXT)).doesNotThrowAnyException();
    }

    @Test
    void aTeamSeesTheWorkspaceFieldsFirstAndThenItsOwnFieldsWithTheirOptions() {
        field(TEAM_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"), option("L"));
        field(null, "Client", TaskCustomFieldType.TEXT);
        field(OTHER_TEAM_ID, "Other team field", TaskCustomFieldType.TEXT);

        List<TaskCustomFieldDto> workspaceAndTeamFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID);

        assertThat(workspaceAndTeamFieldsCombined).extracting(TaskCustomFieldDto::getName).containsExactly("Client", "Size");
        assertThat(workspaceAndTeamFieldsCombined.get(1).getActiveOptions()).extracting(TaskCustomFieldOptionDto::getLabel).containsExactly("S", "M", "L");
        assertThat(workspaceAndTeamFieldsCombined.get(1).getActiveOptions()).extracting(TaskCustomFieldOptionDto::getOrder).containsExactly(0, 1, 2);
    }

    @Test
    void aFieldWithATypeFromALaterReleaseIsLeftOut() {
        field(TEAM_ID, "Known", TaskCustomFieldType.TEXT);
        entityManager.getEntityManager()
                .createNativeQuery("insert into task_custom_field (task_custom_field_id, idate, workspace_id, team_id, name, field_type, \"order\", allow_multiple_values, members_can_add_options, required, show_on_card) values ('field-from-later', current_timestamp, ?, ?, 'Later', 99, 1, false, false, false, false)")
                .setParameter(1, WORKSPACE_ID)
                .setParameter(2, TEAM_ID)
                .executeUpdate();

        List<TaskCustomFieldDto> workspaceAndTeamFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID);

        assertThat(workspaceAndTeamFieldsCombined).extracting(TaskCustomFieldDto::getName).containsExactly("Known");
    }

    @Test
    void removingAFieldHidesItsValuesAndRenumbersTheOtherFields() {
        TaskCustomFieldDto first = field(TEAM_ID, "First", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto second = field(TEAM_ID, "Second", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(first.getTaskCustomFieldId(), "value"), ACCOUNT_ID);

        taskCustomFieldOperationService.removeFieldAndItsValues(first.getTaskCustomFieldId(), ACCOUNT_ID);

        List<TaskCustomFieldDto> workspaceAndTeamFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID);
        assertThat(workspaceAndTeamFieldsCombined).extracting(TaskCustomFieldDto::getTaskCustomFieldId).containsExactly(second.getTaskCustomFieldId());
        assertThat(workspaceAndTeamFieldsCombined.getFirst().getOrder()).isZero();
        assertThat(customFieldsWithValuesReadThroughTheTask()).isEmpty();
    }

    @Test
    void aDeletedOptionStaysOnTheTaskButLeavesTheField() {
        TaskCustomFieldDto size = field(TEAM_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));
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
    void theTaskReadsItsValuesWithTheirFieldDetailsAndTheWorkspaceFieldsFirst() {
        TaskCustomFieldDto size = field(TEAM_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));
        TaskCustomFieldDto client = field(null, "Client", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(size.getTaskCustomFieldId(), optionId(size, "M")), ACCOUNT_ID);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(client.getTaskCustomFieldId(), "Acme"), ACCOUNT_ID);

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();

        assertThat(customFieldsWithValues)
                .extracting(TaskCustomFieldWithValuesDto::getTaskCustomField)
                .extracting(TaskCustomFieldDto::getName, TaskCustomFieldDto::getFieldType, TaskCustomFieldDto::getTeamId)
                .containsExactly(
                        tuple("Client", TaskCustomFieldType.TEXT, null),
                        tuple("Size", TaskCustomFieldType.SELECT, TEAM_ID));
        assertThat(valuesOfField(customFieldsWithValues, client))
                .extracting(TaskCustomFieldValueDto::getTaskId, TaskCustomFieldValueDto::getTaskCustomFieldId, TaskCustomFieldValueDto::getTextValue)
                .containsExactly(tuple(TASK_ID, client.getTaskCustomFieldId(), "Acme"));
        assertThat(valuesOfField(customFieldsWithValues, size)).extracting(value -> value.getOption().getLabel()).containsExactly("M");
    }

    @Test
    void theOptionsOfAMultipleSelectComeInOptionOrderAndNotInPickOrder() {
        TaskCustomFieldInitializeVo labelsField = new TaskCustomFieldInitializeVo();
        labelsField.setWorkspaceId(WORKSPACE_ID);
        labelsField.setTeamId(TEAM_ID);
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
    void aReadRightAfterAWriteInTheSameSessionGetsTheOptionOfTheValue() {
        TaskCustomFieldDto size = field(TEAM_ID, "Size", TaskCustomFieldType.SELECT, option("S"), option("M"));
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, options(size.getTaskCustomFieldId(), optionId(size, "M")), ACCOUNT_ID);

        Task task = entityManager.find(Task.class, TASK_ID);
        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = taskCustomFieldValueDtoConverter.groupActiveValuesByFieldInDisplayOrder(task.getActiveCustomFieldValues());

        assertThat(valuesOfField(customFieldsWithValues, size)).extracting(value -> value.getOption().getLabel()).containsExactly("M");
    }

    @Test
    void anActiveValueOfADeletedFieldIsLeftOut() {
        TaskCustomFieldDto kept = field(TEAM_ID, "Kept", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto deleted = field(TEAM_ID, "Deleted", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(kept.getTaskCustomFieldId(), "kept"), ACCOUNT_ID);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(deleted.getTaskCustomFieldId(), "hidden"), ACCOUNT_ID);
        entityManager.getEntityManager()
                .createNativeQuery("update task_custom_field set passive_id = 'passive-of-field-only' where task_custom_field_id = ?")
                .setParameter(1, deleted.getTaskCustomFieldId())
                .executeUpdate();

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();

        assertThat(customFieldsWithValues).extracting(TaskCustomFieldWithValuesDto::getTaskCustomField).extracting(TaskCustomFieldDto::getName).containsExactly("Kept");
    }

    @Test
    void aValueOfAFieldWithATypeFromALaterReleaseIsLeftOut() {
        TaskCustomFieldDto known = field(TEAM_ID, "Known", TaskCustomFieldType.TEXT);
        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, text(known.getTaskCustomFieldId(), "kept"), ACCOUNT_ID);
        entityManager.getEntityManager()
                .createNativeQuery("insert into task_custom_field (task_custom_field_id, idate, workspace_id, team_id, name, field_type, \"order\", allow_multiple_values, members_can_add_options, required, show_on_card) values ('field-from-later', current_timestamp, ?, ?, 'Later', 99, 1, false, false, false, false)")
                .setParameter(1, WORKSPACE_ID)
                .setParameter(2, TEAM_ID)
                .executeUpdate();
        entityManager.getEntityManager()
                .createNativeQuery("insert into task_custom_field_value (task_custom_field_value_id, idate, task_id, task_custom_field_id, text_value) values ('value-from-later', current_timestamp, ?, 'field-from-later', 'hidden')")
                .setParameter(1, TASK_ID)
                .executeUpdate();

        List<TaskCustomFieldWithValuesDto> customFieldsWithValues = customFieldsWithValuesReadThroughTheTask();

        assertThat(customFieldsWithValues).extracting(TaskCustomFieldWithValuesDto::getTaskCustomField).extracting(TaskCustomFieldDto::getName).containsExactly("Known");
    }

    @Test
    void anOptionLabelIsUniqueInItsFieldInAnyCase() {
        TaskCustomFieldDto size = field(TEAM_ID, "Size", TaskCustomFieldType.SELECT, option("Medium"));

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.initializeOption(size.getTaskCustomFieldId(), option("MEDIUM")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.label-taken");
    }

    @Test
    void replacingAValueLeavesOnlyTheNewValues() {
        TaskCustomFieldDto labels = field(TEAM_ID, "Labels", TaskCustomFieldType.SELECT, option("A"), option("B"), option("C"));
        TaskCustomFieldDto client = field(TEAM_ID, "Client", TaskCustomFieldType.TEXT);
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
    void aReorderMustNameEveryFieldOfTheScopeOnce() {
        TaskCustomFieldDto first = field(TEAM_ID, "First", TaskCustomFieldType.TEXT);
        TaskCustomFieldDto second = field(TEAM_ID, "Second", TaskCustomFieldType.TEXT);

        assertThatThrownBy(() -> taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrTeamScope(WORKSPACE_ID, TEAM_ID, List.of(second.getTaskCustomFieldId())))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.reorder-list-mismatch");

        taskCustomFieldOperationService.reorderFieldsOfWorkspaceOrTeamScope(WORKSPACE_ID, TEAM_ID, List.of(second.getTaskCustomFieldId(), first.getTaskCustomFieldId()));

        assertThat(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined(WORKSPACE_ID, TEAM_ID))
                .extracting(TaskCustomFieldDto::getName)
                .containsExactly("Second", "First");
    }
}

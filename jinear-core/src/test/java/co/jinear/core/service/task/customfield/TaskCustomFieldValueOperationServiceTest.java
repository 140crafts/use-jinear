package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.repository.task.TaskCustomFieldValueRepository;
import co.jinear.core.service.passive.PassiveService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskCustomFieldValueOperationServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String FIELD_ID = "field-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskCustomFieldValueRepository taskCustomFieldValueRepository;
    @Mock
    private PassiveService passiveService;
    @Mock
    private EntityManager entityManager;

    private TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;

    @BeforeEach
    void setUp() {
        taskCustomFieldValueOperationService = new TaskCustomFieldValueOperationService(
                taskCustomFieldValueRepository,
                passiveService,
                entityManager
        );
    }

    @Test
    void should_replace_values_by_passivizing_old_rows_then_saving_new_rows_then_clearing_session() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");
        TaskCustomFieldValueVo vo = valueVo();
        vo.setTextValue("Acme");

        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(passiveService, taskCustomFieldValueRepository, entityManager);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(taskCustomFieldValueRepository).passivizeActiveValuesOfTaskField(TASK_ID, FIELD_ID, "passive-1");
        inOrder.verify(taskCustomFieldValueRepository).saveAllAndFlush(Mockito.anyList());
        inOrder.verify(entityManager).clear();
    }

    @Test
    void should_save_one_row_per_filled_column_with_trimmed_text() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");
        TaskCustomFieldValueVo vo = valueVo();
        vo.setTextValue("  Acme  ");
        vo.setNumberValue(new BigDecimal("2.50"));
        vo.setDateValue(LocalDate.of(2026, 12, 1));
        vo.setBooleanValue(false);
        vo.setOptionIds(List.of("option-1", "option-2"));
        vo.setAccountIds(List.of("account-2"));

        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID);

        List<TaskCustomFieldValue> rows = savedRows();
        assertThat(rows).hasSize(7);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.getTaskId()).isEqualTo(TASK_ID);
            assertThat(row.getTaskCustomFieldId()).isEqualTo(FIELD_ID);
        });
        assertThat(rows).extracting(TaskCustomFieldValue::getTextValue).containsOnly("Acme", null);
        assertThat(rows.stream().map(TaskCustomFieldValue::getTextValue).filter(java.util.Objects::nonNull)).containsExactly("Acme");
        assertThat(rows.stream().map(TaskCustomFieldValue::getNumberValue).filter(java.util.Objects::nonNull)).containsExactly(new BigDecimal("2.50"));
        assertThat(rows.stream().map(TaskCustomFieldValue::getDateValue).filter(java.util.Objects::nonNull)).containsExactly(LocalDate.of(2026, 12, 1));
        assertThat(rows.stream().map(TaskCustomFieldValue::getBooleanValue).filter(java.util.Objects::nonNull)).containsExactly(false);
        assertThat(rows.stream().map(TaskCustomFieldValue::getOptionId).filter(java.util.Objects::nonNull)).containsExactly("option-1", "option-2");
        assertThat(rows.stream().map(TaskCustomFieldValue::getAccountId).filter(java.util.Objects::nonNull)).containsExactly("account-2");
    }

    @Test
    void should_save_no_row_when_replacing_with_nothing() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");

        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, valueVo(), ACCOUNT_ID);

        assertThat(savedRows()).isEmpty();
        verify(taskCustomFieldValueRepository).passivizeActiveValuesOfTaskField(TASK_ID, FIELD_ID, "passive-1");
    }

    @Test
    void should_save_no_text_row_when_text_is_blank() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");
        TaskCustomFieldValueVo vo = valueVo();
        vo.setTextValue("   ");

        taskCustomFieldValueOperationService.replaceValuesOfTaskField(TASK_ID, vo, ACCOUNT_ID);

        assertThat(savedRows()).isEmpty();
    }

    @Test
    void should_clear_values_with_passive_of_performing_account() {
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");

        taskCustomFieldValueOperationService.clearValuesOfTaskField(TASK_ID, FIELD_ID, ACCOUNT_ID);

        verify(taskCustomFieldValueRepository).passivizeActiveValuesOfTaskField(TASK_ID, FIELD_ID, "passive-1");
        Mockito.verifyNoInteractions(entityManager);
    }

    @Test
    void should_initialize_values_of_new_task_with_all_fields_in_one_save() {
        TaskCustomFieldValueVo client = valueVo();
        client.setTextValue("Acme");
        TaskCustomFieldValueVo labels = new TaskCustomFieldValueVo();
        labels.setTaskCustomFieldId("field-2");
        labels.setOptionIds(List.of("option-1", "option-2"));

        taskCustomFieldValueOperationService.initializeValuesOfNewTask(TASK_ID, List.of(client, labels));

        List<TaskCustomFieldValue> rows = savedRows();
        assertThat(rows)
                .extracting(TaskCustomFieldValue::getTaskCustomFieldId, TaskCustomFieldValue::getTextValue, TaskCustomFieldValue::getOptionId)
                .containsExactly(
                        org.assertj.core.api.Assertions.tuple(FIELD_ID, "Acme", null),
                        org.assertj.core.api.Assertions.tuple("field-2", null, "option-1"),
                        org.assertj.core.api.Assertions.tuple("field-2", null, "option-2"));
        verify(entityManager).clear();
        Mockito.verifyNoInteractions(passiveService);
    }

    @Test
    void should_initialize_nothing_for_task_without_values() {
        taskCustomFieldValueOperationService.initializeValuesOfNewTask(TASK_ID, List.of());

        assertThat(savedRows()).isEmpty();
    }

    @Test
    void should_passivize_values_of_field_on_all_tasks() {
        taskCustomFieldValueOperationService.passivizeValuesOfFieldOnAllTasks(FIELD_ID, "passive-1");

        verify(taskCustomFieldValueRepository).passivizeActiveValuesOfFieldOnAllTasks(FIELD_ID, "passive-1");
    }

    private List<TaskCustomFieldValue> savedRows() {
        ArgumentCaptor<List<TaskCustomFieldValue>> captor = ArgumentCaptor.forClass(List.class);
        verify(taskCustomFieldValueRepository).saveAllAndFlush(captor.capture());
        return captor.getValue();
    }

    private TaskCustomFieldValueVo valueVo() {
        TaskCustomFieldValueVo vo = new TaskCustomFieldValueVo();
        vo.setTaskCustomFieldId(FIELD_ID);
        return vo;
    }
}

package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskReminder;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/reminder_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/reminder_repository_revert.sql")
class TaskReminderRepositoryTest extends BaseJpaTest {

    @Autowired
    private TaskReminderRepository taskReminderRepository;

    @Test
    void should_find_active_task_reminder_by_id_and_convert_its_type() {
        Optional<TaskReminder> taskReminder = taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull("jpa-rr-tr-due");

        assertThat(taskReminder).isPresent();
        assertThat(taskReminder.get().getTaskReminderType()).isEqualTo(TaskReminderType.DUE_DATE);
        assertThat(taskReminder.get().getTaskId()).isEqualTo("jpa-rr-task");
        assertThat(taskReminder.get().getReminderId()).isEqualTo("jpa-rr-reminder-b");
    }

    @Test
    void should_not_find_passive_task_reminder_by_id() {
        Optional<TaskReminder> taskReminder = taskReminderRepository.findByTaskReminderIdAndPassiveIdIsNull("jpa-rr-tr-old");

        assertThat(taskReminder).isEmpty();
    }

    @Test
    void should_find_active_task_reminder_of_task_by_type() {
        Optional<TaskReminder> taskReminder = taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull("jpa-rr-task", TaskReminderType.ASSIGNED_DATE);

        assertThat(taskReminder).isPresent();
        assertThat(taskReminder.get().getTaskReminderId()).isEqualTo("jpa-rr-tr-assigned");
    }

    @Test
    void should_not_find_passive_task_reminder_by_type() {
        Optional<TaskReminder> taskReminder = taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull("jpa-rr-task", TaskReminderType.SPECIFIC_DATE);

        assertThat(taskReminder).isEmpty();
    }

    @Test
    void should_not_find_task_reminder_of_another_task_by_type() {
        Optional<TaskReminder> taskReminder = taskReminderRepository.findFirstByTaskIdAndTaskReminderTypeAndPassiveIdIsNull("jpa-rr-task-4", TaskReminderType.ASSIGNED_DATE);

        assertThat(taskReminder).isEmpty();
    }

    @Test
    void should_list_active_task_reminders_of_task() {
        List<TaskReminder> taskReminders = taskReminderRepository.findAllByTaskIdAndPassiveIdIsNull("jpa-rr-task");

        assertThat(taskReminders)
                .extracting(TaskReminder::getTaskReminderId)
                .containsExactlyInAnyOrder("jpa-rr-tr-assigned", "jpa-rr-tr-due");
    }

    @Test
    void should_list_active_task_reminders_oldest_first_with_reminder_loaded() {
        List<TaskReminder> taskReminders = taskReminderRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateAsc("jpa-rr-task");
        testEntityManager.clear();

        assertThat(taskReminders)
                .extracting(TaskReminder::getTaskReminderId)
                .containsExactly("jpa-rr-tr-due", "jpa-rr-tr-assigned");
        assertThat(taskReminders)
                .extracting(taskReminder -> taskReminder.getReminder().getReminderId())
                .containsExactly("jpa-rr-reminder-b", "jpa-rr-reminder-a");
    }

    @Test
    void should_find_active_task_reminder_by_task_id_and_reminder_id() {
        Optional<TaskReminder> taskReminder = taskReminderRepository.findByTaskIdAndReminderIdAndPassiveIdIsNull("jpa-rr-task", "jpa-rr-reminder-a");

        assertThat(taskReminder).isPresent();
        assertThat(taskReminder.get().getTaskReminderId()).isEqualTo("jpa-rr-tr-assigned");
    }

    @Test
    void should_not_find_task_reminder_when_reminder_belongs_to_another_task_or_is_passive() {
        Optional<TaskReminder> otherTask = taskReminderRepository.findByTaskIdAndReminderIdAndPassiveIdIsNull("jpa-rr-task", "jpa-rr-reminder-other");
        Optional<TaskReminder> passive = taskReminderRepository.findByTaskIdAndReminderIdAndPassiveIdIsNull("jpa-rr-task", "jpa-rr-reminder-old");

        assertThat(otherTask).isEmpty();
        assertThat(passive).isEmpty();
    }
}

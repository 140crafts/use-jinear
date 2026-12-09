package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.entity.reminder.ReminderJob;
import co.jinear.core.model.entity.task.TaskReminder;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TaskReminderConverterTest extends BaseTest {

    private final TaskReminderConverter taskReminderConverter = Mappers.getMapper(TaskReminderConverter.class);

    @Test
    void should_map_task_reminder_to_dto() {
        TaskReminder taskReminder = new TaskReminder();
        taskReminder.setTaskReminderId("task-reminder-1");
        taskReminder.setTaskId("task-1");
        taskReminder.setReminderId("reminder-1");
        taskReminder.setTaskReminderType(TaskReminderType.DUE_DATE);

        TaskReminderDto result = taskReminderConverter.map(taskReminder);

        assertThat(result.getTaskReminderId()).isEqualTo("task-reminder-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getTaskReminderType()).isEqualTo(TaskReminderType.DUE_DATE);
    }

    @Test
    void should_map_reminder_job_without_reminder() {
        ZonedDateTime date = ZonedDateTime.parse("2027-03-01T09:00:00Z");
        ReminderJob reminderJob = new ReminderJob();
        reminderJob.setReminderJobId("job-1");
        reminderJob.setReminderId("reminder-1");
        reminderJob.setDate(date);
        reminderJob.setReminderJobStatus(ReminderJobStatus.PENDING);

        ReminderJobDto result = taskReminderConverter.map(reminderJob);

        assertThat(result.getReminderJobId()).isEqualTo("job-1");
        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getDate()).isEqualTo(date);
        assertThat(result.getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
        assertThat(result.getReminder()).isNull();
    }
}

package co.jinear.core.converter.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.vo.mail.TaskReminderMailVo;
import co.jinear.core.system.util.ZonedDateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskReminderMailVoMapperTest extends BaseTest {

    private static final ZonedDateTime JOB_DATE = ZonedDateTime.parse("2027-03-01T09:30:00Z");

    @Mock
    private TaskTagConverter taskTagConverter;

    private TaskReminderMailVoMapper taskReminderMailVoMapper;

    @BeforeEach
    void setUp() {
        taskReminderMailVoMapper = new TaskReminderMailVoMapper(taskTagConverter);
    }

    @Test
    void should_map_all_fields_of_task_and_reminder() {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("TEAM-7");

        TaskReminderMailVo result = taskReminderMailVoMapper.map("user@example.com", LocaleType.TR, "Europe/Istanbul", taskDto, taskReminder(), job());

        assertThat(result.getEmail()).isEqualTo("user@example.com");
        assertThat(result.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getTaskTitle()).isEqualTo("Write tests");
        assertThat(result.getTaskReminderType()).isEqualTo(TaskReminderType.DUE_DATE);
        assertThat(result.getWorkspaceUsername()).isEqualTo("acme");
        assertThat(result.getTaskDetail()).isEqualTo("<p>detail</p>");
        assertThat(result.getTaskTag()).isEqualTo("TEAM-7");
    }

    @Test
    void should_format_job_date_in_the_time_zone_of_the_account() {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("TEAM-7");

        TaskReminderMailVo result = taskReminderMailVoMapper.map("user@example.com", LocaleType.EN, "Asia/Tokyo", taskDto, taskReminder(), job());

        String expected = ZonedDateHelper.formatWithDateTimeFormat1(JOB_DATE.withZoneSameInstant(ZoneId.of("Asia/Tokyo")));
        assertThat(result.getAccountLocaleDate()).isEqualTo(expected);
    }

    @Test
    void should_use_empty_detail_when_task_has_no_description() {
        TaskDto taskDto = task();
        taskDto.setDescription(null);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("TEAM-7");

        TaskReminderMailVo result = taskReminderMailVoMapper.map("user@example.com", LocaleType.EN, "UTC", taskDto, taskReminder(), job());

        assertThat(result.getTaskDetail()).isEmpty();
    }

    @Test
    void should_leave_workspace_username_empty_when_task_has_no_workspace() {
        TaskDto taskDto = task();
        taskDto.setWorkspace(null);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("TEAM-7");

        TaskReminderMailVo result = taskReminderMailVoMapper.map("user@example.com", LocaleType.EN, "UTC", taskDto, taskReminder(), job());

        assertThat(result.getWorkspaceUsername()).isNull();
    }

    @Test
    @Disabled("JIN-635")
    void should_map_mail_without_local_date_when_account_has_no_time_zone() {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("TEAM-7");

        TaskReminderMailVo result = taskReminderMailVoMapper.map("user@example.com", LocaleType.EN, null, taskDto, taskReminder(), job());

        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getAccountLocaleDate()).isNull();
    }

    private TaskDto task() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("acme");
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setValue("<p>detail</p>");
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setTitle("Write tests");
        taskDto.setWorkspace(workspaceDto);
        taskDto.setDescription(richTextDto);
        return taskDto;
    }

    private TaskReminderDto taskReminder() {
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setTaskReminderType(TaskReminderType.DUE_DATE);
        return taskReminderDto;
    }

    private ReminderJobDto job() {
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setDate(JOB_DATE);
        return reminderJobDto;
    }
}

package co.jinear.core.converter.reminder;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskReminderNotificationConverterTest extends BaseTest {

    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private TaskTagConverter taskTagConverter;

    private FeProperties feProperties;
    private TaskReminderNotificationConverter taskReminderNotificationConverter;

    @BeforeEach
    void setUp() {
        feProperties = new FeProperties();
        feProperties.setTaskUrl("https://app.example.com/{workspaceName}/tasks/{taskTag}");
        taskReminderNotificationConverter = new TaskReminderNotificationConverter(localeStringService, taskTagConverter, feProperties);
    }

    @Test
    void should_map_task_and_subscriber_to_notification() {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("PROJECT-7");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.TR)).thenReturn("Due soon");

        NotificationSendVo result = taskReminderNotificationConverter.convert(subscriber(true), taskDto, reminder(TaskReminderType.DUE_DATE));

        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getProjectId()).isEqualTo("project-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getTaskTag()).isEqualTo("PROJECT-7");
        assertThat(result.getRelatedTaskTag()).isEqualTo("PROJECT-7");
        assertThat(result.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(result.getTitle()).isEqualTo("[PROJECT-7] Write tests");
        assertThat(result.getText()).isEqualTo("Due soon");
        assertThat(result.getLaunchUrl()).isEqualTo("https://app.example.com/acme/tasks/PROJECT-7");
        assertThat(result.getNotificationType()).isEqualTo(NotificationType.TASK_REMINDER);
        assertThat(result.getIsSilent()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "ASSIGNED_DATE, TASK_REMINDER_TYPE_ASSIGNED_DATE",
            "DUE_DATE, TASK_REMINDER_TYPE_DUE_DATE",
            "SPECIFIC_DATE, TASK_REMINDER_TYPE_SPECIFIC_DATE"
    })
    void should_pick_locale_string_of_reminder_type(TaskReminderType taskReminderType, LocaleStringType localeStringType) {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("PROJECT-7");
        when(localeStringService.retrieveLocalString(localeStringType, LocaleType.TR)).thenReturn("text-" + localeStringType);

        NotificationSendVo result = taskReminderNotificationConverter.convert(subscriber(true), taskDto, reminder(taskReminderType));

        assertThat(result.getText()).isEqualTo("text-" + localeStringType);
    }

    @Test
    void should_send_silent_notification_when_push_permission_is_false() {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("PROJECT-7");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.TR)).thenReturn("Due soon");

        NotificationSendVo result = taskReminderNotificationConverter.convert(subscriber(false), taskDto, reminder(TaskReminderType.DUE_DATE));

        assertThat(result.getIsSilent()).isTrue();
    }

    @Test
    void should_send_audible_notification_when_push_permission_is_unknown() {
        TaskDto taskDto = task();
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("PROJECT-7");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.TR)).thenReturn("Due soon");

        NotificationSendVo result = taskReminderNotificationConverter.convert(subscriber(null), taskDto, reminder(TaskReminderType.DUE_DATE));

        assertThat(result.getIsSilent()).isFalse();
    }

    @Test
    void should_use_empty_workspace_name_in_url_when_task_has_no_workspace() {
        TaskDto taskDto = task();
        taskDto.setWorkspace(null);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("PROJECT-7");
        when(localeStringService.retrieveLocalString(LocaleStringType.TASK_REMINDER_TYPE_DUE_DATE, LocaleType.TR)).thenReturn("Due soon");

        NotificationSendVo result = taskReminderNotificationConverter.convert(subscriber(true), taskDto, reminder(TaskReminderType.DUE_DATE));

        assertThat(result.getLaunchUrl()).isEqualTo("https://app.example.com//tasks/PROJECT-7");
    }

    private TaskDto task() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("acme");
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setWorkspaceId("workspace-1");
        taskDto.setProjectId("project-1");
        taskDto.setTitle("Write tests");
        taskDto.setWorkspace(workspaceDto);
        return taskDto;
    }

    private TaskReminderDto reminder(TaskReminderType taskReminderType) {
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setTaskReminderType(taskReminderType);
        return taskReminderDto;
    }

    private TaskSubscriptionWithCommunicationPreferencesDto subscriber(Boolean hasPushNotificationPermission) {
        TaskSubscriptionWithCommunicationPreferencesDto dto = new TaskSubscriptionWithCommunicationPreferencesDto();
        dto.setAccountId("account-1");
        dto.setLocaleType(LocaleType.TR);
        dto.setHasPushNotificationPermission(hasPushNotificationPermission);
        return dto;
    }
}

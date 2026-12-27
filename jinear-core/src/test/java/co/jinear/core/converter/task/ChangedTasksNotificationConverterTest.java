package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.ChangedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.ChangedTasksOfSubscriberVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

class ChangedTasksNotificationConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-member";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TASK_LIST_URL = "https://app.jinear.test/jinear-it/tasks/jit/tasks";

    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private TaskListUrlConverter taskListUrlConverter;

    private ChangedTasksNotificationConverter changedTasksNotificationConverter;

    @BeforeEach
    void setUp() {
        changedTasksNotificationConverter = new ChangedTasksNotificationConverter(
                localeStringService,
                new TaskTagConverter(),
                taskListUrlConverter
        );
    }

    @Test
    void should_map_two_tasks_of_one_project_to_one_notification() {
        givenTexts();
        ChangedTasksOfSubscriberVo vo = buildVo(
                buildChangedTask("project-1", 1, "Write ${taskCount} notes", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE),
                buildChangedTask("project-1", 2, "Fix login", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE));

        NotificationSendVo notificationSendVo = changedTasksNotificationConverter.mapToNotificationSendVo(vo);

        assertThat(notificationSendVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(notificationSendVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(notificationSendVo.getProjectId()).isEqualTo("project-1");
        assertThat(notificationSendVo.getTaskId()).isNull();
        assertThat(notificationSendVo.getTaskTag()).isNull();
        assertThat(notificationSendVo.getTitle()).isEqualTo("Assignee Changed (2 Tasks)");
        assertThat(notificationSendVo.getText()).isEqualTo("[1] Write ${taskCount} notes, [2] Fix login");
        assertThat(notificationSendVo.getLaunchUrl()).isEqualTo(TASK_LIST_URL);
        assertThat(notificationSendVo.getIsSilent()).isFalse();
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.TASK_CHANGE_ASSIGNEE);
        assertThat(notificationSendVo.getSenderSessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_show_first_three_tasks_and_no_project_when_tasks_are_in_different_projects() {
        givenTexts();
        ChangedTasksOfSubscriberVo vo = buildVo(
                buildChangedTask("project-1", 1, "A", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE),
                buildChangedTask("project-1", 2, "B", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE),
                buildChangedTask("project-2", 3, "C", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE),
                buildChangedTask("project-2", 4, "D", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE));

        NotificationSendVo notificationSendVo = changedTasksNotificationConverter.mapToNotificationSendVo(vo);

        assertThat(notificationSendVo.getProjectId()).isNull();
        assertThat(notificationSendVo.getTitle()).isEqualTo("Assignee Changed (4 Tasks)");
        assertThat(notificationSendVo.getText()).isEqualTo("[1] A, [2] B, [3] C, ...");
    }

    @Test
    void should_name_both_changes_once_when_both_dates_changed() {
        givenTexts();
        ChangedTasksOfSubscriberVo vo = buildVo(
                buildChangedTask("project-1", 1, "A", WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE, WorkspaceActivityType.TASK_CHANGE_DUE_DATE),
                buildChangedTask("project-1", 2, "B", WorkspaceActivityType.TASK_CHANGE_DUE_DATE));

        NotificationSendVo notificationSendVo = changedTasksNotificationConverter.mapToNotificationSendVo(vo);

        assertThat(notificationSendVo.getTitle()).isEqualTo("Assigned Date Changed, Due Date Changed (2 Tasks)");
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.WORKSPACE_ACTIVITY);
    }

    @Test
    void should_map_to_mail_with_link_to_task_list() {
        givenTexts();
        when(localeStringService.retrieveLocalString(LocaleStringType.CHANGED_TASKS_NOTIFICATION_SUBTEXT, LocaleType.EN)).thenReturn("Visit the task list");
        when(localeStringService.retrieveLocalString(LocaleStringType.CHANGED_TASKS_NOTIFICATION_CTA_LABEL, LocaleType.EN)).thenReturn("Go To Tasks");
        ChangedTasksOfSubscriberVo vo = buildVo(
                buildChangedTask("project-1", 1, "A", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE),
                buildChangedTask("project-1", 2, "B", WorkspaceActivityType.TASK_CHANGE_ASSIGNEE));

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = changedTasksNotificationConverter.mapToMailVo(vo);

        assertThat(mailVo.getEmail()).isEqualTo("member@jinear.test");
        assertThat(mailVo.getPreferredLocale()).isEqualTo(LocaleType.EN);
        assertThat(mailVo.getMailTitle()).isEqualTo("Assignee Changed (2 Tasks)");
        assertThat(mailVo.getMailBodyTitle()).isEqualTo("Assignee Changed (2 Tasks)");
        assertThat(mailVo.getMailBodyText()).isEqualTo("[1] A, [2] B");
        assertThat(mailVo.getMailBodySubtext()).isEqualTo("Visit the task list");
        assertThat(mailVo.getCtaLabel()).isEqualTo("Go To Tasks");
        assertThat(mailVo.getHref()).isEqualTo(TASK_LIST_URL);
    }

    private void givenTexts() {
        lenient().when(taskListUrlConverter.urlOfTaskListWithTasksOfWorkspace(anyList())).thenReturn(TASK_LIST_URL);
        lenient().when(localeStringService.retrieveLocalString(LocaleStringType.CHANGED_TASKS_NOTIFICATION_TASK_COUNT, LocaleType.EN)).thenReturn("${taskCount} Tasks");
        lenient().when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_CHANGE_ASSIGNEE, LocaleType.EN)).thenReturn("Assignee Changed");
        lenient().when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_CHANGE_ASSIGNED_DATE, LocaleType.EN)).thenReturn("Assigned Date Changed");
        lenient().when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_CHANGE_DUE_DATE, LocaleType.EN)).thenReturn("Due Date Changed");
    }

    private ChangedTasksOfSubscriberVo buildVo(ChangedTaskDto... changedTasks) {
        ChangedTasksOfSubscriberVo vo = new ChangedTasksOfSubscriberVo();
        vo.setSubscriber(new TaskSubscriptionWithCommunicationPreferencesDto("task-1", ACCOUNT_ID, "member@jinear.test", LocaleType.EN, "Europe/Istanbul", true, true));
        vo.setChangedTasks(List.of(changedTasks));
        vo.setPerformingAccountSessionId(SESSION_ID);
        return vo;
    }

    private ChangedTaskDto buildChangedTask(String projectId, Integer projectTagNo, String title, WorkspaceActivityType... activityTypes) {
        TaskDto taskDto = new TaskDto();
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(projectId);
        taskDto.setProjectTagNo(projectTagNo);
        taskDto.setTitle(title);
        return new ChangedTaskDto(taskDto, List.of(activityTypes));
    }
}

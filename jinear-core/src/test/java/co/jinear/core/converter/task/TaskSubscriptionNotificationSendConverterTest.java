package co.jinear.core.converter.task;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskSubscriptionNotificationSendConverterTest extends BaseTest {

    private static final String TASK_URL_TEMPLATE = "https://app.jinear.test/{workspaceName}/task/{taskTag}";
    private static final String TASK_TAG = "jit-12";
    private static final String ACCOUNT_ID = "account-member";
    private static final String SESSION_ID = "session-1";

    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private TaskTagConverter taskTagConverter;

    private TaskSubscriptionNotificationSendConverter taskSubscriptionNotificationSendConverter;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setTaskUrl(TASK_URL_TEMPLATE);
        taskSubscriptionNotificationSendConverter = new TaskSubscriptionNotificationSendConverter(
                localeStringService,
                taskTagConverter,
                feProperties
        );
    }

    @Test
    void should_map() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(true);
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.TR)).thenReturn("Task title changed");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(notificationSendVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(notificationSendVo.getProjectId()).isEqualTo("project-1");
        assertThat(notificationSendVo.getTaskId()).isEqualTo("task-1");
        assertThat(notificationSendVo.getTaskTag()).isEqualTo(TASK_TAG);
        assertThat(notificationSendVo.getRelatedTaskTag()).isEqualTo(TASK_TAG);
        assertThat(notificationSendVo.getTitle()).isEqualTo("Task title changed");
        assertThat(notificationSendVo.getText()).isEqualTo("[jit-12] Write release notes");
        assertThat(notificationSendVo.getLaunchUrl()).isEqualTo("https://app.jinear.test/jinear-it/task/jit-12");
        assertThat(notificationSendVo.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(notificationSendVo.getIsSilent()).isFalse();
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.EDIT_TASK_TITLE);
        assertThat(notificationSendVo.getSenderSessionId()).isEqualTo(SESSION_ID);
        assertThat(notificationSendVo.getThreadId()).isNull();
    }

    @Test
    void should_map_silent_notification_when_subscriber_has_no_push_permission() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(false);
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.TR)).thenReturn("Task title changed");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getIsSilent()).isTrue();
    }

    @Test
    void should_map_generic_title_and_type_when_activity_has_no_own_notification() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(true);
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.TASK_BOARD_ENTRY_INIT);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_GENERIC_ACTIVITY, LocaleType.TR)).thenReturn("Task updated");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getTitle()).isEqualTo("Task updated");
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.WORKSPACE_ACTIVITY);
    }

    @Test
    void should_leave_workspace_part_of_launch_url_empty_when_workspace_is_missing() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(true);
        TaskDto taskDto = buildTask();
        taskDto.setWorkspace(null);
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.TR)).thenReturn("Task title changed");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getLaunchUrl()).isEqualTo("https://app.jinear.test//task/jit-12");
    }

    private TaskSubscriptionWithCommunicationPreferencesDto buildSubscription(Boolean hasPushNotificationPermission) {
        return new TaskSubscriptionWithCommunicationPreferencesDto("task-1", ACCOUNT_ID, "member@jinear.test", LocaleType.TR, "Europe/Istanbul", true, hasPushNotificationPermission);
    }

    private TaskDto buildTask() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("jinear-it");
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setWorkspaceId("workspace-1");
        taskDto.setProjectId("project-1");
        taskDto.setTitle("Write release notes");
        taskDto.setWorkspace(workspaceDto);
        return taskDto;
    }

    private NotifyTaskSubscribersVo buildNotifyVo(TaskDto taskDto, WorkspaceActivityType workspaceActivityType) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(taskDto);
        notifyTaskSubscribersVo.setWorkspaceActivityType(workspaceActivityType);
        notifyTaskSubscribersVo.setPerformingAccountSessionId(SESSION_ID);
        return notifyTaskSubscribersVo;
    }

    @Test
    void should_map_custom_field_change_with_own_type_and_title_with_field_name() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(true);
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        notifyTaskSubscribersVo.setCustomFieldName("Story Points");
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_UPDATE_CUSTOM_FIELD, LocaleType.TR)).thenReturn("${fieldName} Changed");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getTitle()).isEqualTo("Story Points Changed");
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.TASK_UPDATE_CUSTOM_FIELD);
    }

    @Test
    void should_keep_field_name_that_looks_like_placeholder_as_it_is() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(true);
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        notifyTaskSubscribersVo.setCustomFieldName("${fieldName}");
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_UPDATE_CUSTOM_FIELD, LocaleType.TR)).thenReturn("${fieldName} Changed");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getTitle()).isEqualTo("${fieldName} Changed");
    }

    @Test
    void should_keep_task_title_that_looks_like_placeholder_as_it_is() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription(true);
        TaskDto taskDto = buildTask();
        taskDto.setTitle("Pay $5 for ${taskTag} and ${taskTitle}");
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.TR)).thenReturn("Task title changed");

        NotificationSendVo notificationSendVo = taskSubscriptionNotificationSendConverter.mapToNotificationSendVo(subscription, notifyTaskSubscribersVo);

        assertThat(notificationSendVo.getText()).isEqualTo("[jit-12] Pay $5 for ${taskTag} and ${taskTitle}");
    }
}

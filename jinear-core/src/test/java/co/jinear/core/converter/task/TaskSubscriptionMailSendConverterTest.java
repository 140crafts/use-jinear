package co.jinear.core.converter.task;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.mail.GenericInfoWithSubInfoMailWithCtaButtonVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskSubscriptionMailSendConverterTest extends BaseTest {

    private static final String TASK_URL_TEMPLATE = "https://app.jinear.test/{workspaceName}/task/{taskTag}";
    private static final String TASK_TAG = "jit-12";

    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private TaskTagConverter taskTagConverter;

    private TaskSubscriptionMailSendConverter taskSubscriptionMailSendConverter;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setTaskUrl(TASK_URL_TEMPLATE);
        taskSubscriptionMailSendConverter = new TaskSubscriptionMailSendConverter(
                localeStringService,
                taskTagConverter,
                feProperties
        );
    }

    @Test
    void should_map() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription();
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.EN)).thenReturn("Task title changed");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL, LocaleType.EN)).thenReturn("Visit the task page for more detail.");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL, LocaleType.EN)).thenReturn("Open task");

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscription, notifyTaskSubscribersVo);

        assertThat(mailVo.getEmail()).isEqualTo("member@jinear.test");
        assertThat(mailVo.getPreferredLocale()).isEqualTo(LocaleType.EN);
        assertThat(mailVo.getMailBodyTitle()).isEqualTo("Task title changed");
        assertThat(mailVo.getMailBodyText()).isEqualTo("[jit-12] Write release notes");
        assertThat(mailVo.getMailTitle()).isEqualTo("[jit-12] Write release notes Task title changed");
        assertThat(mailVo.getMailBodySubtext()).isEqualTo("Visit the task page for more detail.");
        assertThat(mailVo.getCtaLabel()).isEqualTo("Open task");
        assertThat(mailVo.getHref()).isEqualTo("https://app.jinear.test/jinear-it/task/jit-12");
    }

    @Test
    void should_map_generic_title_when_activity_has_no_own_title() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription();
        TaskDto taskDto = buildTask();
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.ATTACHMENT_ADDED);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_GENERIC_ACTIVITY, LocaleType.EN)).thenReturn("Task updated");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL, LocaleType.EN)).thenReturn("Visit the task page for more detail.");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL, LocaleType.EN)).thenReturn("Open task");

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscription, notifyTaskSubscribersVo);

        assertThat(mailVo.getMailBodyTitle()).isEqualTo("Task updated");
    }

    @Test
    void should_leave_workspace_part_of_link_empty_when_workspace_is_missing() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription();
        TaskDto taskDto = buildTask();
        taskDto.setWorkspace(null);
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.EN)).thenReturn("Task title changed");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL, LocaleType.EN)).thenReturn("Visit the task page for more detail.");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL, LocaleType.EN)).thenReturn("Open task");

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscription, notifyTaskSubscribersVo);

        assertThat(mailVo.getHref()).isEqualTo("https://app.jinear.test//task/jit-12");
    }

    @Test
    void should_keep_task_title_that_looks_like_placeholder_as_it_is() {
        TaskSubscriptionWithCommunicationPreferencesDto subscription = buildSubscription();
        TaskDto taskDto = buildTask();
        taskDto.setTitle("Pay $5 for ${taskTag} and ${taskTitle}");
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = buildNotifyVo(taskDto, WorkspaceActivityType.EDIT_TASK_TITLE);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn(TASK_TAG);
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_EDIT_TASK_TITLE, LocaleType.EN)).thenReturn("Task title changed");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_SUBTEXT_VISIT_TASK_PAGE_TO_GET_MORE_DETAIL, LocaleType.EN)).thenReturn("Visit the task page for more detail.");
        when(localeStringService.retrieveLocalString(LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_CTA_LABEL, LocaleType.EN)).thenReturn("Open task");

        GenericInfoWithSubInfoMailWithCtaButtonVo mailVo = taskSubscriptionMailSendConverter.mapToGenericMailWithSubInfoMailVo(subscription, notifyTaskSubscribersVo);

        assertThat(mailVo.getMailBodyText()).isEqualTo("[jit-12] Pay $5 for ${taskTag} and ${taskTitle}");
    }

    private TaskSubscriptionWithCommunicationPreferencesDto buildSubscription() {
        return new TaskSubscriptionWithCommunicationPreferencesDto("task-1", "account-member", "member@jinear.test", LocaleType.EN, "Europe/Istanbul", true, false);
    }

    private TaskDto buildTask() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("jinear-it");
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setTitle("Write release notes");
        taskDto.setWorkspace(workspaceDto);
        return taskDto;
    }

    private NotifyTaskSubscribersVo buildNotifyVo(TaskDto taskDto, WorkspaceActivityType workspaceActivityType) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(taskDto);
        notifyTaskSubscribersVo.setWorkspaceActivityType(workspaceActivityType);
        return notifyTaskSubscribersVo;
    }
}

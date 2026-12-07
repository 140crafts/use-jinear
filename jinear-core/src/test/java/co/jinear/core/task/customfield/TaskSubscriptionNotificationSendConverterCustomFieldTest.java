package co.jinear.core.task.customfield;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.converter.task.TaskSubscriptionNotificationSendConverter;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.service.mail.LocaleStringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static co.jinear.core.model.enumtype.localestring.LocaleStringType.WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_UPDATE_CUSTOM_FIELD;
import static org.assertj.core.api.Assertions.assertThat;

class TaskSubscriptionNotificationSendConverterCustomFieldTest {

    private final LocaleStringService localeStringService = Mockito.mock(LocaleStringService.class);
    private final TaskTagConverter taskTagConverter = Mockito.mock(TaskTagConverter.class);
    private final FeProperties feProperties = Mockito.mock(FeProperties.class);
    private final TaskSubscriptionNotificationSendConverter converter = new TaskSubscriptionNotificationSendConverter(localeStringService, taskTagConverter, feProperties);

    private final TaskDto task = new TaskDto();
    private final TaskSubscriptionWithCommunicationPreferencesDto subscription = new TaskSubscriptionWithCommunicationPreferencesDto();

    @BeforeEach
    void setUp() {
        task.setTaskId("task-1");
        task.setTitle("Release");
        subscription.setAccountId("subscriber");
        subscription.setLocaleType(LocaleType.EN);
        subscription.setHasPushNotificationPermission(true);
        Mockito.when(taskTagConverter.retrieveTaskTag(task)).thenReturn("JIN-12");
        Mockito.when(feProperties.getTaskUrl()).thenReturn("https://app.jinear.test/{workspaceName}/task/{taskTag}");
        Mockito.when(localeStringService.retrieveLocalString(WORKSPACE_ACTIVITY_NOTIFICATION_TITLE_TASK_UPDATE_CUSTOM_FIELD, LocaleType.EN))
                .thenReturn("${fieldName} Changed");
    }

    private NotifyTaskSubscribersVo customFieldChange(String customFieldName) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(task);
        notifyTaskSubscribersVo.setWorkspaceActivityType(WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        notifyTaskSubscribersVo.setCustomFieldName(customFieldName);
        return notifyTaskSubscribersVo;
    }

    @Test
    void aCustomFieldChangeHasItsOwnTypeAndATitleWithTheFieldName() {
        NotificationSendVo notificationSendVo = converter.mapToNotificationSendVo(subscription, customFieldChange("Story Points"));

        assertThat(notificationSendVo.getTitle()).isEqualTo("Story Points Changed");
        assertThat(notificationSendVo.getNotificationType()).isEqualTo(NotificationType.TASK_UPDATE_CUSTOM_FIELD);
    }

    @Test
    void aFieldNameThatLooksLikeAPlaceholderStaysAsItIs() {
        NotificationSendVo notificationSendVo = converter.mapToNotificationSendVo(subscription, customFieldChange("${fieldName}"));

        assertThat(notificationSendVo.getTitle()).isEqualTo("${fieldName} Changed");
    }
}

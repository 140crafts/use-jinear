package co.jinear.core.service.reminder.process.strategy.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.reminder.TaskReminderMailVoMapper;
import co.jinear.core.converter.reminder.TaskReminderNotificationConverter;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.mail.TaskReminderMailVo;
import co.jinear.core.model.vo.notification.NotificationSendVo;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.notification.NotificationCreateService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskReminderAccountReachOutServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";

    @Mock
    private TaskReminderMailVoMapper taskReminderMailVoMapper;
    @Mock
    private MailService mailService;
    @Mock
    private NotificationCreateService notificationCreateService;
    @Mock
    private TaskReminderNotificationConverter taskReminderNotificationConverter;
    @Mock
    private TaskSubscriptionListingService taskSubscriptionListingService;

    private TaskReminderAccountReachOutService taskReminderAccountReachOutService;
    private TaskDto taskDto;
    private TaskReminderDto taskReminderDto;
    private ReminderJobDto reminderJobDto;

    @BeforeEach
    void setUp() {
        taskReminderAccountReachOutService = new TaskReminderAccountReachOutService(
                taskReminderMailVoMapper,
                mailService,
                notificationCreateService,
                taskReminderNotificationConverter,
                taskSubscriptionListingService
        );
        taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskReminderDto = new TaskReminderDto();
        reminderJobDto = new ReminderJobDto();
    }

    @Test
    void should_send_push_notification_to_every_subscriber_and_mail_only_to_subscribers_with_email_permission() throws Exception {
        TaskSubscriptionWithCommunicationPreferencesDto withMail = subscriber("with@example.com", true);
        TaskSubscriptionWithCommunicationPreferencesDto withoutMail = subscriber("without@example.com", false);
        TaskSubscriptionWithCommunicationPreferencesDto unknownMail = subscriber("unknown@example.com", null);
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(withMail, withoutMail, unknownMail));
        NotificationSendVo notification = new NotificationSendVo();
        when(taskReminderNotificationConverter.convert(Mockito.any(), Mockito.eq(taskDto), Mockito.eq(taskReminderDto))).thenReturn(notification);
        TaskReminderMailVo mailVo = new TaskReminderMailVo();
        when(taskReminderMailVoMapper.map("with@example.com", LocaleType.EN, "UTC", taskDto, taskReminderDto, reminderJobDto)).thenReturn(mailVo);

        taskReminderAccountReachOutService.notify(taskDto, taskReminderDto, reminderJobDto);

        Mockito.verify(notificationCreateService, Mockito.times(3)).create(notification);
        Mockito.verify(mailService).sendTaskReminderMail(mailVo);
        Mockito.verify(mailService, Mockito.times(1)).sendTaskReminderMail(Mockito.any());
    }

    @Test
    void should_do_nothing_when_task_has_no_subscribers() {
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of());

        taskReminderAccountReachOutService.notify(taskDto, taskReminderDto, reminderJobDto);

        verifyNoInteractions(notificationCreateService, mailService, taskReminderMailVoMapper, taskReminderNotificationConverter);
    }

    @Test
    void should_keep_sending_when_a_push_notification_fails() throws Exception {
        TaskSubscriptionWithCommunicationPreferencesDto first = subscriber("a@example.com", true);
        TaskSubscriptionWithCommunicationPreferencesDto second = subscriber("b@example.com", true);
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(first, second));
        NotificationSendVo firstNotification = notification("first");
        NotificationSendVo secondNotification = notification("second");
        when(taskReminderNotificationConverter.convert(first, taskDto, taskReminderDto)).thenReturn(firstNotification);
        when(taskReminderNotificationConverter.convert(second, taskDto, taskReminderDto)).thenReturn(secondNotification);
        doThrow(new IllegalStateException()).when(notificationCreateService).create(firstNotification);
        when(taskReminderMailVoMapper.map(Mockito.anyString(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any())).thenAnswer(invocation -> mail(invocation.getArgument(0)));

        taskReminderAccountReachOutService.notify(taskDto, taskReminderDto, reminderJobDto);

        Mockito.verify(notificationCreateService).create(secondNotification);
        Mockito.verify(mailService, Mockito.times(2)).sendTaskReminderMail(Mockito.any());
    }

    @Test
    void should_keep_sending_when_a_mail_fails() throws Exception {
        TaskSubscriptionWithCommunicationPreferencesDto first = subscriber("a@example.com", true);
        TaskSubscriptionWithCommunicationPreferencesDto second = subscriber("b@example.com", true);
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(first, second));
        when(taskReminderNotificationConverter.convert(Mockito.any(), Mockito.any(), Mockito.any())).thenAnswer(invocation -> notification(invocation.<TaskSubscriptionWithCommunicationPreferencesDto>getArgument(0).getEmail()));
        TaskReminderMailVo firstMail = mail("a@example.com");
        TaskReminderMailVo secondMail = mail("b@example.com");
        when(taskReminderMailVoMapper.map("a@example.com", LocaleType.EN, "UTC", taskDto, taskReminderDto, reminderJobDto)).thenReturn(firstMail);
        when(taskReminderMailVoMapper.map("b@example.com", LocaleType.EN, "UTC", taskDto, taskReminderDto, reminderJobDto)).thenReturn(secondMail);
        doThrow(new Exception()).when(mailService).sendTaskReminderMail(firstMail);

        taskReminderAccountReachOutService.notify(taskDto, taskReminderDto, reminderJobDto);

        Mockito.verify(mailService).sendTaskReminderMail(secondMail);
        Mockito.verify(notificationCreateService, Mockito.times(2)).create(Mockito.any());
    }

    @Test
    void should_not_send_mail_when_nobody_has_email_permission() throws Exception {
        TaskSubscriptionWithCommunicationPreferencesDto subscriber = subscriber("a@example.com", false);
        when(taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(subscriber));
        when(taskReminderNotificationConverter.convert(subscriber, taskDto, taskReminderDto)).thenReturn(new NotificationSendVo());

        taskReminderAccountReachOutService.notify(taskDto, taskReminderDto, reminderJobDto);

        Mockito.verify(mailService, never()).sendTaskReminderMail(Mockito.any());
        verifyNoInteractions(taskReminderMailVoMapper);
    }

    private NotificationSendVo notification(String accountId) {
        NotificationSendVo notificationSendVo = new NotificationSendVo();
        notificationSendVo.setAccountId(accountId);
        return notificationSendVo;
    }

    private TaskReminderMailVo mail(String email) {
        TaskReminderMailVo taskReminderMailVo = new TaskReminderMailVo();
        taskReminderMailVo.setEmail(email);
        taskReminderMailVo.setTaskId(TASK_ID);
        return taskReminderMailVo;
    }

    private TaskSubscriptionWithCommunicationPreferencesDto subscriber(String email, Boolean hasEmailPermission) {
        TaskSubscriptionWithCommunicationPreferencesDto dto = new TaskSubscriptionWithCommunicationPreferencesDto();
        dto.setAccountId("account-" + email);
        dto.setEmail(email);
        dto.setLocaleType(LocaleType.EN);
        dto.setTimeZone("UTC");
        dto.setHasEmailPermission(hasEmailPermission);
        dto.setHasPushNotificationPermission(true);
        return dto;
    }
}

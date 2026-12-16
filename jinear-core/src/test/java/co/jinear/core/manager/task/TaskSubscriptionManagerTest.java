package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskSubscriptionDto;
import co.jinear.core.model.response.task.TaskSubscribersListingResponse;
import co.jinear.core.model.response.task.TaskSubscriptionResponse;
import co.jinear.core.model.vo.task.TaskSubscriptionInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.subscription.TaskSubscriptionListingService;
import co.jinear.core.service.task.subscription.TaskSubscriptionOperationService;
import co.jinear.core.service.task.subscription.TaskSubscriptionRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskSubscriptionManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String TASK_ID = "task-1";
    private static final String SUBSCRIPTION_ID = "subscription-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskSubscriptionConverter taskSubscriptionConverter;
    @Mock
    private TaskSubscriptionOperationService taskSubscriptionOperationService;
    @Mock
    private TaskSubscriptionRetrieveService taskSubscriptionRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private TaskSubscriptionListingService taskSubscriptionListingService;

    private TaskSubscriptionManager taskSubscriptionManager;

    @BeforeEach
    void setUp() {
        taskSubscriptionManager = new TaskSubscriptionManager(
                sessionInfoService,
                taskAccessValidator,
                taskSubscriptionConverter,
                taskSubscriptionOperationService,
                taskSubscriptionRetrieveService,
                passiveService,
                taskSubscriptionListingService
        );
    }

    @Test
    void should_retrieve_task_subscription_of_account() {
        TaskSubscriptionDto taskSubscriptionDto = buildSubscriptionDto();
        TaskSubscriptionResponse taskSubscriptionResponse = new TaskSubscriptionResponse();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionRetrieveService.retrieveOptional(ACCOUNT_ID, TASK_ID)).thenReturn(Optional.of(taskSubscriptionDto));
        when(taskSubscriptionConverter.map(taskSubscriptionDto)).thenReturn(taskSubscriptionResponse);

        TaskSubscriptionResponse response = taskSubscriptionManager.retrieveTaskSubscription(TASK_ID);

        assertThat(response).isSameAs(taskSubscriptionResponse);
        InOrder inOrder = inOrder(sessionInfoService, taskAccessValidator, taskSubscriptionRetrieveService, taskSubscriptionConverter);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionRetrieveService).retrieveOptional(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionConverter).map(taskSubscriptionDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_retrieve_empty_response_when_account_is_not_subscribed() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionRetrieveService.retrieveOptional(ACCOUNT_ID, TASK_ID)).thenReturn(Optional.empty());

        TaskSubscriptionResponse response = taskSubscriptionManager.retrieveTaskSubscription(TASK_ID);

        assertThat(response.getTaskSubscriptionDto()).isNull();
        verifyNoInteractions(taskSubscriptionConverter);
    }

    @Test
    void should_refuse_subscription_retrieval_when_task_is_hidden_from_account() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskSubscriptionManager.retrieveTaskSubscription(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskSubscriptionRetrieveService, taskSubscriptionConverter);
    }

    @Test
    void should_retrieve_all_subscribers_of_task() {
        List<TaskSubscriptionDto> subscribers = List.of(buildSubscriptionDto());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionListingService.listTaskSubscribers(TASK_ID)).thenReturn(subscribers);

        TaskSubscribersListingResponse response = taskSubscriptionManager.retrieveAllSubscribers(TASK_ID);

        assertThat(response.getTaskSubscriptionDtoList()).isSameAs(subscribers);
        InOrder inOrder = inOrder(sessionInfoService, taskAccessValidator, taskSubscriptionListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionListingService).listTaskSubscribers(TASK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_subscriber_listing_when_task_is_hidden_from_account() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskSubscriptionManager.retrieveAllSubscribers(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskSubscriptionListingService);
    }

    @Test
    void should_initialize_task_subscription() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        TaskSubscriptionDto taskSubscriptionDto = buildSubscriptionDto();
        TaskSubscriptionResponse taskSubscriptionResponse = new TaskSubscriptionResponse();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionConverter.map(ACCOUNT_ID, TASK_ID)).thenReturn(taskSubscriptionInitializeVo);
        when(taskSubscriptionOperationService.initializeTaskSubscription(taskSubscriptionInitializeVo)).thenReturn(Optional.of(taskSubscriptionDto));
        when(taskSubscriptionConverter.map(taskSubscriptionDto)).thenReturn(taskSubscriptionResponse);

        TaskSubscriptionResponse response = taskSubscriptionManager.initializeTaskSubscription(TASK_ID);

        assertThat(response).isSameAs(taskSubscriptionResponse);
        InOrder inOrder = inOrder(sessionInfoService, taskAccessValidator, taskSubscriptionConverter, taskSubscriptionOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionConverter).map(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionOperationService).initializeTaskSubscription(taskSubscriptionInitializeVo);
        inOrder.verify(taskSubscriptionConverter).map(taskSubscriptionDto);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(taskSubscriptionRetrieveService);
    }

    @Test
    void should_return_existing_subscription_when_account_is_already_subscribed() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        TaskSubscriptionDto existingTaskSubscriptionDto = buildSubscriptionDto();
        TaskSubscriptionResponse taskSubscriptionResponse = new TaskSubscriptionResponse();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionConverter.map(ACCOUNT_ID, TASK_ID)).thenReturn(taskSubscriptionInitializeVo);
        when(taskSubscriptionOperationService.initializeTaskSubscription(taskSubscriptionInitializeVo)).thenReturn(Optional.empty());
        when(taskSubscriptionRetrieveService.retrieve(ACCOUNT_ID, TASK_ID)).thenReturn(existingTaskSubscriptionDto);
        when(taskSubscriptionConverter.map(existingTaskSubscriptionDto)).thenReturn(taskSubscriptionResponse);

        TaskSubscriptionResponse response = taskSubscriptionManager.initializeTaskSubscription(TASK_ID);

        assertThat(response).isSameAs(taskSubscriptionResponse);
    }

    @Test
    void should_refuse_subscription_when_task_is_hidden_from_account() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskSubscriptionManager.initializeTaskSubscription(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskSubscriptionConverter, taskSubscriptionOperationService);
    }

    @Test
    void should_remove_task_subscription_and_give_passive_to_account() {
        TaskSubscriptionDto taskSubscriptionDto = buildSubscriptionDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionRetrieveService.retrieve(ACCOUNT_ID, TASK_ID)).thenReturn(taskSubscriptionDto);
        when(taskSubscriptionOperationService.removeTaskSubscription(SUBSCRIPTION_ID)).thenReturn(PASSIVE_ID);

        taskSubscriptionManager.removeTaskSubscription(TASK_ID);

        InOrder inOrder = inOrder(sessionInfoService, taskAccessValidator, taskSubscriptionRetrieveService, taskSubscriptionOperationService, passiveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionRetrieveService).retrieve(ACCOUNT_ID, TASK_ID);
        inOrder.verify(taskSubscriptionOperationService).removeTaskSubscription(SUBSCRIPTION_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_subscription_removal_when_account_is_not_subscribed() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskSubscriptionRetrieveService.retrieve(ACCOUNT_ID, TASK_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskSubscriptionManager.removeTaskSubscription(TASK_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskSubscriptionOperationService, passiveService);
    }

    @Test
    void should_refuse_subscription_removal_when_task_is_hidden_from_account() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, TASK_ID);

        assertThatThrownBy(() -> taskSubscriptionManager.removeTaskSubscription(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskSubscriptionRetrieveService, taskSubscriptionOperationService, passiveService);
    }

    private TaskSubscriptionDto buildSubscriptionDto() {
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();
        taskSubscriptionDto.setTaskSubscriptionId(SUBSCRIPTION_ID);
        taskSubscriptionDto.setTaskId(TASK_ID);
        taskSubscriptionDto.setAccountId(ACCOUNT_ID);
        return taskSubscriptionDto;
    }
}

package co.jinear.core.service.task.subscription;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskSubscriptionDto;
import co.jinear.core.model.entity.task.TaskSubscription;
import co.jinear.core.model.vo.task.TaskSubscriptionInitializeVo;
import co.jinear.core.repository.task.TaskSubscriptionRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskSubscriptionOperationServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String TASK_ID = "task-1";
    private static final String SUBSCRIPTION_ID = "subscription-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private TaskSubscriptionRepository taskSubscriptionRepository;
    @Mock
    private TaskSubscriptionConverter taskSubscriptionConverter;
    @Mock
    private TaskSubscriptionRetrieveService taskSubscriptionRetrieveService;
    @Mock
    private PassiveService passiveService;

    private TaskSubscriptionOperationService taskSubscriptionOperationService;

    @BeforeEach
    void setUp() {
        taskSubscriptionOperationService = new TaskSubscriptionOperationService(
                taskSubscriptionRepository,
                taskSubscriptionConverter,
                taskSubscriptionRetrieveService,
                passiveService
        );
    }

    @Test
    void should_save_subscription_when_account_is_not_subscribed() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = buildInitializeVo();
        TaskSubscription taskSubscription = new TaskSubscription();
        TaskSubscription savedTaskSubscription = new TaskSubscription();
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();
        when(taskSubscriptionRetrieveService.checkSubscriptionExists(ACCOUNT_ID, TASK_ID)).thenReturn(false);
        when(taskSubscriptionConverter.map(taskSubscriptionInitializeVo)).thenReturn(taskSubscription);
        when(taskSubscriptionRepository.save(taskSubscription)).thenReturn(savedTaskSubscription);
        when(taskSubscriptionConverter.map(savedTaskSubscription)).thenReturn(taskSubscriptionDto);

        Optional<TaskSubscriptionDto> result = taskSubscriptionOperationService.initializeTaskSubscription(taskSubscriptionInitializeVo);

        assertThat(result).containsSame(taskSubscriptionDto);
    }

    @Test
    void should_return_empty_without_saving_when_account_is_already_subscribed() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = buildInitializeVo();
        when(taskSubscriptionRetrieveService.checkSubscriptionExists(ACCOUNT_ID, TASK_ID)).thenReturn(true);

        Optional<TaskSubscriptionDto> result = taskSubscriptionOperationService.initializeTaskSubscription(taskSubscriptionInitializeVo);

        assertThat(result).isEmpty();
        verifyNoInteractions(taskSubscriptionConverter, taskSubscriptionRepository);
    }

    @Test
    void should_passivize_subscription_and_return_passive_id() {
        TaskSubscription taskSubscription = new TaskSubscription();
        when(taskSubscriptionRetrieveService.retrieveEntity(SUBSCRIPTION_ID)).thenReturn(taskSubscription);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String passiveId = taskSubscriptionOperationService.removeTaskSubscription(SUBSCRIPTION_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(taskSubscription.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(taskSubscriptionRepository).save(taskSubscription);
    }

    @Test
    void should_throw_exception_when_removed_subscription_does_not_exist() {
        when(taskSubscriptionRetrieveService.retrieveEntity(SUBSCRIPTION_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskSubscriptionOperationService.removeTaskSubscription(SUBSCRIPTION_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService, taskSubscriptionRepository);
    }

    private TaskSubscriptionInitializeVo buildInitializeVo() {
        TaskSubscriptionInitializeVo taskSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        taskSubscriptionInitializeVo.setAccountId(ACCOUNT_ID);
        taskSubscriptionInitializeVo.setTaskId(TASK_ID);
        return taskSubscriptionInitializeVo;
    }
}

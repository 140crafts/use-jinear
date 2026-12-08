package co.jinear.core.service.task.subscription;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskSubscriptionDto;
import co.jinear.core.model.entity.task.TaskSubscription;
import co.jinear.core.repository.task.TaskSubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TaskSubscriptionRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String TASK_ID = "task-1";
    private static final String SUBSCRIPTION_ID = "subscription-1";

    @Mock
    private TaskSubscriptionRepository taskSubscriptionRepository;
    @Mock
    private TaskSubscriptionConverter taskSubscriptionConverter;

    private TaskSubscriptionRetrieveService taskSubscriptionRetrieveService;

    @BeforeEach
    void setUp() {
        taskSubscriptionRetrieveService = new TaskSubscriptionRetrieveService(
                taskSubscriptionRepository,
                taskSubscriptionConverter
        );
    }

    @Test
    void should_retrieve_active_subscription_by_id() {
        TaskSubscription taskSubscription = new TaskSubscription();
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();
        when(taskSubscriptionRepository.findByTaskSubscriptionIdAndPassiveIdIsNull(SUBSCRIPTION_ID)).thenReturn(Optional.of(taskSubscription));
        when(taskSubscriptionConverter.map(taskSubscription)).thenReturn(taskSubscriptionDto);

        TaskSubscriptionDto result = taskSubscriptionRetrieveService.retrieve(SUBSCRIPTION_ID);

        assertThat(result).isSameAs(taskSubscriptionDto);
    }

    @Test
    void should_throw_exception_when_subscription_id_is_unknown() {
        when(taskSubscriptionRepository.findByTaskSubscriptionIdAndPassiveIdIsNull(SUBSCRIPTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskSubscriptionRetrieveService.retrieve(SUBSCRIPTION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_optional_subscription_of_account() {
        TaskSubscription taskSubscription = new TaskSubscription();
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();
        when(taskSubscriptionRepository.findByAccountIdAndTaskIdAndPassiveIdIsNull(ACCOUNT_ID, TASK_ID)).thenReturn(Optional.of(taskSubscription));
        when(taskSubscriptionConverter.map(taskSubscription)).thenReturn(taskSubscriptionDto);

        Optional<TaskSubscriptionDto> result = taskSubscriptionRetrieveService.retrieveOptional(ACCOUNT_ID, TASK_ID);

        assertThat(result).containsSame(taskSubscriptionDto);
    }

    @Test
    void should_retrieve_empty_optional_when_account_is_not_subscribed() {
        when(taskSubscriptionRepository.findByAccountIdAndTaskIdAndPassiveIdIsNull(ACCOUNT_ID, TASK_ID)).thenReturn(Optional.empty());

        Optional<TaskSubscriptionDto> result = taskSubscriptionRetrieveService.retrieveOptional(ACCOUNT_ID, TASK_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_subscription_of_account() {
        TaskSubscription taskSubscription = new TaskSubscription();
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();
        when(taskSubscriptionRepository.findByAccountIdAndTaskIdAndPassiveIdIsNull(ACCOUNT_ID, TASK_ID)).thenReturn(Optional.of(taskSubscription));
        when(taskSubscriptionConverter.map(taskSubscription)).thenReturn(taskSubscriptionDto);

        TaskSubscriptionDto result = taskSubscriptionRetrieveService.retrieve(ACCOUNT_ID, TASK_ID);

        assertThat(result).isSameAs(taskSubscriptionDto);
    }

    @Test
    void should_throw_exception_when_account_is_not_subscribed() {
        when(taskSubscriptionRepository.findByAccountIdAndTaskIdAndPassiveIdIsNull(ACCOUNT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskSubscriptionRetrieveService.retrieve(ACCOUNT_ID, TASK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_subscription_entity() {
        TaskSubscription taskSubscription = new TaskSubscription();
        when(taskSubscriptionRepository.findByTaskSubscriptionIdAndPassiveIdIsNull(SUBSCRIPTION_ID)).thenReturn(Optional.of(taskSubscription));

        TaskSubscription result = taskSubscriptionRetrieveService.retrieveEntity(SUBSCRIPTION_ID);

        assertThat(result).isSameAs(taskSubscription);
    }

    @Test
    void should_throw_exception_when_subscription_entity_does_not_exist() {
        when(taskSubscriptionRepository.findByTaskSubscriptionIdAndPassiveIdIsNull(SUBSCRIPTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskSubscriptionRetrieveService.retrieveEntity(SUBSCRIPTION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_true_when_active_subscription_exists() {
        when(taskSubscriptionRepository.countAllByAccountIdAndTaskIdAndPassiveIdIsNull(ACCOUNT_ID, TASK_ID)).thenReturn(1L);

        boolean subscriptionExists = taskSubscriptionRetrieveService.checkSubscriptionExists(ACCOUNT_ID, TASK_ID);

        assertThat(subscriptionExists).isTrue();
    }

    @Test
    void should_return_false_when_no_active_subscription_exists() {
        when(taskSubscriptionRepository.countAllByAccountIdAndTaskIdAndPassiveIdIsNull(ACCOUNT_ID, TASK_ID)).thenReturn(0L);

        boolean subscriptionExists = taskSubscriptionRetrieveService.checkSubscriptionExists(ACCOUNT_ID, TASK_ID);

        assertThat(subscriptionExists).isFalse();
    }
}

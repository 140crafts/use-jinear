package co.jinear.core.service.task.subscription;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.DetailedTaskSubscriptionDto;
import co.jinear.core.model.dto.task.TaskSubscriptionDto;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.entity.task.TaskSubscription;
import co.jinear.core.repository.task.TaskSubscriptionRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskSubscriptionListingServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskSubscriptionRepository taskSubscriptionRepository;
    @Mock
    private TaskSubscriptionConverter taskSubscriptionConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private TaskSubscriptionListingService taskSubscriptionListingService;

    @BeforeEach
    void setUp() {
        taskSubscriptionListingService = new TaskSubscriptionListingService(
                taskSubscriptionRepository,
                taskSubscriptionConverter,
                accountRetrieveService
        );
    }

    @Test
    void should_list_subscribers_with_their_plain_profiles() {
        TaskSubscription taskSubscription = new TaskSubscription();
        TaskSubscriptionDto taskSubscriptionDto = new TaskSubscriptionDto();
        taskSubscriptionDto.setAccountId(ACCOUNT_ID);
        PlainAccountProfileDto plainAccountProfileDto = new PlainAccountProfileDto();
        when(taskSubscriptionRepository.findAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(List.of(taskSubscription));
        when(taskSubscriptionConverter.map(taskSubscription)).thenReturn(taskSubscriptionDto);
        when(accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID)).thenReturn(plainAccountProfileDto);

        List<TaskSubscriptionDto> subscribers = taskSubscriptionListingService.listTaskSubscribers(TASK_ID);

        assertThat(subscribers).containsExactly(taskSubscriptionDto);
        assertThat(taskSubscriptionDto.getPlainAccountProfileDto()).isSameAs(plainAccountProfileDto);
    }

    @Test
    void should_list_no_subscriber_when_task_has_none() {
        when(taskSubscriptionRepository.findAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(List.of());

        List<TaskSubscriptionDto> subscribers = taskSubscriptionListingService.listTaskSubscribers(TASK_ID);

        assertThat(subscribers).isEmpty();
        verifyNoInteractions(accountRetrieveService);
    }

    @Test
    void should_list_detailed_subscribers_with_their_accounts() {
        TaskSubscription taskSubscription = new TaskSubscription();
        DetailedTaskSubscriptionDto detailedTaskSubscriptionDto = new DetailedTaskSubscriptionDto();
        detailedTaskSubscriptionDto.setAccountId(ACCOUNT_ID);
        AccountDto accountDto = new AccountDto();
        when(taskSubscriptionRepository.findAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(List.of(taskSubscription));
        when(taskSubscriptionConverter.mapDetailed(taskSubscription)).thenReturn(detailedTaskSubscriptionDto);
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(accountDto);

        List<DetailedTaskSubscriptionDto> subscribers = taskSubscriptionListingService.listDetailedTaskSubscribers(TASK_ID);

        assertThat(subscribers).containsExactly(detailedTaskSubscriptionDto);
        assertThat(detailedTaskSubscriptionDto.getAccountDto()).isSameAs(accountDto);
    }

    @Test
    void should_retrieve_subscribers_with_communication_info_from_repository() {
        TaskSubscriptionWithCommunicationPreferencesDto subscriber = new TaskSubscriptionWithCommunicationPreferencesDto();
        when(taskSubscriptionRepository.retrieveSubscribersWithCommunicationInfo(TASK_ID)).thenReturn(List.of(subscriber));

        List<TaskSubscriptionWithCommunicationPreferencesDto> subscribers = taskSubscriptionListingService.retrieveSubscribersWithCommunicationInfo(TASK_ID);

        assertThat(subscribers).containsExactly(subscriber);
    }
}

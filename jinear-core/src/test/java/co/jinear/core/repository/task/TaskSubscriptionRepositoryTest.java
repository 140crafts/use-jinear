package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.dto.task.TaskSubscriptionWithCommunicationPreferencesDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskSubscriptionRepositoryTest extends BaseJpaTest {

    private static final String TASK_ID = "jpa-task-open-1";

    @Autowired
    private TaskSubscriptionRepository taskSubscriptionRepository;

    @Test
    void should_retrieve_active_subscribers_with_their_communication_permissions() {
        List<TaskSubscriptionWithCommunicationPreferencesDto> subscribers = taskSubscriptionRepository.retrieveSubscribersWithCommunicationInfo(TASK_ID);

        assertThat(subscribers)
                .extracting(
                        TaskSubscriptionWithCommunicationPreferencesDto::getAccountId,
                        TaskSubscriptionWithCommunicationPreferencesDto::getEmail,
                        TaskSubscriptionWithCommunicationPreferencesDto::getLocaleType,
                        TaskSubscriptionWithCommunicationPreferencesDto::getTimeZone,
                        TaskSubscriptionWithCommunicationPreferencesDto::getHasEmailPermission,
                        TaskSubscriptionWithCommunicationPreferencesDto::getHasPushNotificationPermission)
                .containsExactlyInAnyOrder(
                        tuple("jpa-task-account-owner", "owner@jpa.test", LocaleType.EN, "Europe/Istanbul", true, false),
                        tuple("jpa-task-account-member", "member@jpa.test", LocaleType.TR, "UTC", false, true));
    }

    @Test
    void should_retrieve_active_subscribers_of_each_given_task() {
        List<TaskSubscriptionWithCommunicationPreferencesDto> subscribers = taskSubscriptionRepository.retrieveSubscribersOfEachTaskWithCommunicationInfo(List.of(TASK_ID, "jpa-task-missing"));

        assertThat(subscribers)
                .extracting(
                        TaskSubscriptionWithCommunicationPreferencesDto::getTaskId,
                        TaskSubscriptionWithCommunicationPreferencesDto::getAccountId,
                        TaskSubscriptionWithCommunicationPreferencesDto::getHasPushNotificationPermission)
                .containsExactly(
                        tuple(TASK_ID, "jpa-task-account-member", true),
                        tuple(TASK_ID, "jpa-task-account-owner", false));
    }

    @Test
    void should_count_only_active_subscriptions_of_the_account() {
        long activeCount = taskSubscriptionRepository.countAllByAccountIdAndTaskIdAndPassiveIdIsNull("jpa-task-account-owner", TASK_ID);
        long removedCount = taskSubscriptionRepository.countAllByAccountIdAndTaskIdAndPassiveIdIsNull("jpa-task-account-unsubscribed", TASK_ID);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(removedCount).isZero();
    }
}

package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.payments.Subscription;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.SubscriptionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/jpa_subscription_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/jpa_subscription_revert.sql")
class SubscriptionRepositoryTest extends BaseJpaTest {

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Test
    void should_find_the_active_subscription_by_payments_service_id_with_its_status() {
        Optional<Subscription> subscription = subscriptionRepository.findByPaymentsServiceSubscriptionIdAndPassiveIdIsNull("jpa-paddle-active");

        assertThat(subscription).isPresent();
        assertThat(subscription.get().getSubscriptionId()).isEqualTo("jpa-subscription-active");
        assertThat(subscription.get().getSubscriptionStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
    }

    @Test
    void should_not_find_a_deleted_subscription_by_payments_service_id() {
        Optional<Subscription> subscription = subscriptionRepository.findByPaymentsServiceSubscriptionIdAndPassiveIdIsNull("jpa-paddle-deleted");

        assertThat(subscription).isEmpty();
    }

    @Test
    void should_find_the_active_subscription_of_a_workspace() {
        Optional<Subscription> subscription = subscriptionRepository.findByWorkspaceIdAndPassiveIdIsNull("jpa-workspace");

        assertThat(subscription).isPresent();
        assertThat(subscription.get().getPaymentsServiceSubscriptionId()).isEqualTo("jpa-paddle-active");
    }

    @Test
    void should_not_find_a_subscription_of_a_workspace_whose_subscription_is_deleted() {
        Optional<Subscription> subscription = subscriptionRepository.findByWorkspaceIdAndPassiveIdIsNull("jpa-workspace-2");

        assertThat(subscription).isEmpty();
    }

    @Test
    void should_store_the_database_value_of_the_status() {
        Subscription subscription = subscriptionRepository.findById("jpa-subscription-active").orElseThrow();
        subscription.setSubscriptionStatus(SubscriptionStatus.PAUSED);
        subscriptionRepository.saveAndFlush(subscription);
        testEntityManager.clear();

        Subscription reloaded = subscriptionRepository.findById("jpa-subscription-active").orElseThrow();

        assertThat(reloaded.getSubscriptionStatus()).isEqualTo(SubscriptionStatus.PAUSED);
    }
}

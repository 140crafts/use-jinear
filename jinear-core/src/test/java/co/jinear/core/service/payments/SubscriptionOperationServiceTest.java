package co.jinear.core.service.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.payments.SubscriptionExternalDto;
import co.jinear.core.model.entity.payments.Subscription;
import co.jinear.core.repository.SubscriptionRepository;
import co.jinear.core.service.client.paymentprocessor.model.dto.PassthroughDetailDto;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.PassthroughType;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.SubscriptionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubscriptionOperationServiceTest extends BaseTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    private SubscriptionOperationService subscriptionOperationService;

    @BeforeEach
    void setUp() {
        subscriptionOperationService = new SubscriptionOperationService(subscriptionRepository);
    }

    @Test
    void should_save_a_new_subscription_with_values_of_the_passthrough() {
        SubscriptionExternalDto external = new SubscriptionExternalDto();
        external.setPaymentsServiceSubscriptionId("paddle-1");
        external.setSubscriptionStatus(SubscriptionStatus.TRIALING);
        external.setPassthroughDetails(Set.of(
                passthrough(PassthroughType.ACCOUNT_ID, "account-1"),
                passthrough(PassthroughType.WORKSPACE_ID, "workspace-1")
        ));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        subscriptionOperationService.initializeSubscription(external);

        ArgumentCaptor<Subscription> captor = ArgumentCaptor.forClass(Subscription.class);
        verify(subscriptionRepository).save(captor.capture());
        Subscription saved = captor.getValue();
        assertThat(saved.getPaymentsServiceSubscriptionId()).isEqualTo("paddle-1");
        assertThat(saved.getSubscriptionStatus()).isEqualTo(SubscriptionStatus.TRIALING);
        assertThat(saved.getAccountId()).isEqualTo("account-1");
        assertThat(saved.getWorkspaceId()).isEqualTo("workspace-1");
    }

    @Test
    void should_save_the_subscription_with_the_new_status() {
        Subscription subscription = new Subscription();
        subscription.setSubscriptionStatus(SubscriptionStatus.ACTIVE);

        subscriptionOperationService.updateSubscriptionStatus(subscription, SubscriptionStatus.DELETED);

        verify(subscriptionRepository).save(subscription);
        assertThat(subscription.getSubscriptionStatus()).isEqualTo(SubscriptionStatus.DELETED);
    }

    private PassthroughDetailDto passthrough(PassthroughType passthroughType, String detailValue) {
        PassthroughDetailDto passthroughDetailDto = new PassthroughDetailDto();
        passthroughDetailDto.setPassthroughType(passthroughType);
        passthroughDetailDto.setDetailValue(detailValue);
        return passthroughDetailDto;
    }
}

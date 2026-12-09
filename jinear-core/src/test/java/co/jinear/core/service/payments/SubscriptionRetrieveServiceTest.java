package co.jinear.core.service.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.payments.SubscriptionEntityToSubscriptionDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.payments.SubscriptionDto;
import co.jinear.core.model.entity.payments.Subscription;
import co.jinear.core.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class SubscriptionRetrieveServiceTest extends BaseTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private SubscriptionEntityToSubscriptionDtoConverter converter;

    private SubscriptionRetrieveService subscriptionRetrieveService;

    @BeforeEach
    void setUp() {
        subscriptionRetrieveService = new SubscriptionRetrieveService(subscriptionRepository, converter);
    }

    @Test
    void should_retrieve_the_active_subscription_with_the_payment_service_id() {
        Subscription subscription = new Subscription();
        when(subscriptionRepository.findByPaymentsServiceSubscriptionIdAndPassiveIdIsNull("paddle-1")).thenReturn(Optional.of(subscription));

        Optional<Subscription> retrieved = subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId("paddle-1");

        assertThat(retrieved).containsSame(subscription);
    }

    @Test
    void should_retrieve_an_empty_optional_when_the_payment_service_id_is_unknown() {
        when(subscriptionRepository.findByPaymentsServiceSubscriptionIdAndPassiveIdIsNull("unknown")).thenReturn(Optional.empty());

        Optional<Subscription> retrieved = subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId("unknown");

        assertThat(retrieved).isEmpty();
    }

    @Test
    void should_retrieve_the_subscription_of_a_workspace_as_dto() {
        Subscription subscription = new Subscription();
        SubscriptionDto subscriptionDto = new SubscriptionDto();
        when(subscriptionRepository.findByWorkspaceIdAndPassiveIdIsNull("workspace-1")).thenReturn(Optional.of(subscription));
        when(converter.map(subscription)).thenReturn(subscriptionDto);

        SubscriptionDto retrieved = subscriptionRetrieveService.retrieveSubscriptionWithWorkspaceId("workspace-1");

        assertThat(retrieved).isSameAs(subscriptionDto);
    }

    @Test
    void should_not_find_a_subscription_for_a_workspace_without_one() {
        when(subscriptionRepository.findByWorkspaceIdAndPassiveIdIsNull("workspace-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subscriptionRetrieveService.retrieveSubscriptionWithWorkspaceId("workspace-1"))
                .isInstanceOf(NotFoundException.class);
    }
}

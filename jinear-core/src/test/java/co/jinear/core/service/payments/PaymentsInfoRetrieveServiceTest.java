package co.jinear.core.service.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.payments.ExternalSubscriptionInfoDtoToSubscriptionInfoDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.payments.SubscriptionDto;
import co.jinear.core.model.dto.payments.SubscriptionInfoDto;
import co.jinear.core.service.client.paymentprocessor.PaymentProcessorClient;
import co.jinear.core.service.client.paymentprocessor.model.dto.ExternalSubscriptionInfoDto;
import co.jinear.core.service.client.paymentprocessor.model.response.RetrieveSubscriptionInfoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentsInfoRetrieveServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PAYMENTS_SUBSCRIPTION_ID = "paddle-subscription-1";

    @Mock
    private SubscriptionRetrieveService subscriptionRetrieveService;
    @Mock
    private PaymentProcessorClient paymentProcessorClient;
    @Mock
    private ExternalSubscriptionInfoDtoToSubscriptionInfoDtoConverter converter;

    private PaymentsInfoRetrieveService paymentsInfoRetrieveService;

    @BeforeEach
    void setUp() {
        paymentsInfoRetrieveService = new PaymentsInfoRetrieveService(subscriptionRetrieveService, paymentProcessorClient, converter);
    }

    @Test
    void should_ask_the_processor_with_the_stored_payments_subscription_id_and_convert_the_answer() {
        SubscriptionDto subscriptionDto = new SubscriptionDto();
        subscriptionDto.setPaymentsServiceSubscriptionId(PAYMENTS_SUBSCRIPTION_ID);
        ExternalSubscriptionInfoDto external = new ExternalSubscriptionInfoDto();
        RetrieveSubscriptionInfoResponse processorResponse = new RetrieveSubscriptionInfoResponse();
        processorResponse.setSubscriptionInfo(external);
        SubscriptionInfoDto converted = new SubscriptionInfoDto();
        when(subscriptionRetrieveService.retrieveSubscriptionWithWorkspaceId(WORKSPACE_ID)).thenReturn(subscriptionDto);
        when(paymentProcessorClient.retrieveSubscriptionInfo(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(processorResponse);
        when(converter.convert(external)).thenReturn(converted);

        SubscriptionInfoDto result = paymentsInfoRetrieveService.retrieveSubscriptionInfo(WORKSPACE_ID);

        assertThat(result).isSameAs(converted);
    }

    @Test
    void should_not_call_the_processor_when_the_workspace_has_no_subscription() {
        when(subscriptionRetrieveService.retrieveSubscriptionWithWorkspaceId(WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> paymentsInfoRetrieveService.retrieveSubscriptionInfo(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(paymentProcessorClient, converter);
    }
}

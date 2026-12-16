package co.jinear.core.converter.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.payments.SubscriptionExternalDto;
import co.jinear.core.service.client.paymentprocessor.model.dto.PassthroughDetailDto;
import co.jinear.core.service.client.paymentprocessor.model.dto.subscription.SubscriptionDto;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.PassthroughType;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ClientSubscriptionDtoToSubscriptionExternalDtoConverterTest extends BaseTest {

    private final ClientSubscriptionDtoToSubscriptionExternalDtoConverter converter = new ClientSubscriptionDtoToSubscriptionExternalDtoConverter();

    @Test
    void should_copy_the_subscription_id_status_and_passthrough_details() {
        PassthroughDetailDto passthroughDetailDto = new PassthroughDetailDto();
        passthroughDetailDto.setPassthroughType(PassthroughType.WORKSPACE_ID);
        passthroughDetailDto.setDetailValue("workspace-1");
        SubscriptionDto clientDto = new SubscriptionDto();
        clientDto.setSubscriptionId("paddle-1");
        clientDto.setSubscriptionStatus(SubscriptionStatus.PAST_DUE);
        clientDto.setPassthroughDetails(Set.of(passthroughDetailDto));

        SubscriptionExternalDto external = converter.convert(clientDto);

        assertThat(external.getPaymentsServiceSubscriptionId()).isEqualTo("paddle-1");
        assertThat(external.getSubscriptionStatus()).isEqualTo(SubscriptionStatus.PAST_DUE);
        assertThat(external.getPassthroughDetails()).containsExactly(passthroughDetailDto);
        assertThat(external.getSubscriptionId()).isNull();
    }
}

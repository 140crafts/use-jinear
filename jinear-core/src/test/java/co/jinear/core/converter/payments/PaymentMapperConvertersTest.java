package co.jinear.core.converter.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.payments.SubscriptionDto;
import co.jinear.core.model.dto.payments.SubscriptionInfoDto;
import co.jinear.core.model.entity.payments.Subscription;
import co.jinear.core.service.client.paymentprocessor.model.dto.ExternalSubscriptionEditDto;
import co.jinear.core.service.client.paymentprocessor.model.dto.ExternalSubscriptionInfoDto;
import co.jinear.core.service.client.paymentprocessor.model.dto.ExternalSubscriptionPaymentInfoDto;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.SubscriptionStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMapperConvertersTest extends BaseTest {

    private final ExternalSubscriptionInfoDtoToSubscriptionInfoDtoConverter infoConverter = Mappers.getMapper(ExternalSubscriptionInfoDtoToSubscriptionInfoDtoConverter.class);
    private final SubscriptionEntityToSubscriptionDtoConverter entityConverter = Mappers.getMapper(SubscriptionEntityToSubscriptionDtoConverter.class);

    @Test
    void should_convert_external_subscription_info_with_edit_urls_and_payments() {
        ZonedDateTime cancelsAfter = ZonedDateTime.parse("2026-03-01T00:00:00Z");
        ZonedDateTime eventTime = ZonedDateTime.parse("2026-02-01T00:00:00Z");
        ExternalSubscriptionEditDto editDto = new ExternalSubscriptionEditDto();
        editDto.setCancelUrl("https://cancel");
        editDto.setUpdateUrl("https://update");
        ExternalSubscriptionPaymentInfoDto paymentDto = new ExternalSubscriptionPaymentInfoDto();
        paymentDto.setRelatedEntityId("entity-1");
        paymentDto.setCurrency("EUR");
        paymentDto.setUnitPrice("9.00");
        paymentDto.setReceiptUrl("https://receipt");
        paymentDto.setParsedEventTime(eventTime);
        ExternalSubscriptionInfoDto external = new ExternalSubscriptionInfoDto();
        external.setCancelsAfter(cancelsAfter);
        external.setRetrieveSubscriptionEditInfo(editDto);
        external.setSubscriptionPaymentInfoList(List.of(paymentDto));

        SubscriptionInfoDto converted = infoConverter.convert(external);

        assertThat(converted.getCancelsAfter()).isEqualTo(cancelsAfter);
        assertThat(converted.getRetrieveSubscriptionEditInfo().getCancelUrl()).isEqualTo("https://cancel");
        assertThat(converted.getRetrieveSubscriptionEditInfo().getUpdateUrl()).isEqualTo("https://update");
        assertThat(converted.getSubscriptionPaymentInfoList()).hasSize(1);
        assertThat(converted.getSubscriptionPaymentInfoList().get(0).getRelatedEntityId()).isEqualTo("entity-1");
        assertThat(converted.getSubscriptionPaymentInfoList().get(0).getCurrency()).isEqualTo("EUR");
        assertThat(converted.getSubscriptionPaymentInfoList().get(0).getUnitPrice()).isEqualTo("9.00");
        assertThat(converted.getSubscriptionPaymentInfoList().get(0).getReceiptUrl()).isEqualTo("https://receipt");
        assertThat(converted.getSubscriptionPaymentInfoList().get(0).getParsedEventTime()).isEqualTo(eventTime);
    }

    @Test
    void should_convert_external_subscription_info_without_optional_parts() {
        ExternalSubscriptionInfoDto external = new ExternalSubscriptionInfoDto();

        SubscriptionInfoDto converted = infoConverter.convert(external);

        assertThat(converted.getCancelsAfter()).isNull();
        assertThat(converted.getRetrieveSubscriptionEditInfo()).isNull();
    }

    @Test
    void should_convert_a_null_external_subscription_info_to_null() {
        SubscriptionInfoDto convertedNullInfo = infoConverter.convert(null);

        assertThat(convertedNullInfo).isNull();
    }

    @Test
    void should_convert_subscription_entity_to_dto() {
        Subscription subscription = new Subscription();
        subscription.setSubscriptionId("subscription-1");
        subscription.setPaymentsServiceSubscriptionId("paddle-1");
        subscription.setSubscriptionStatus(SubscriptionStatus.PAUSED);
        subscription.setWorkspaceId("workspace-1");
        subscription.setAccountId("account-1");

        SubscriptionDto dto = entityConverter.map(subscription);

        assertThat(dto.getSubscriptionId()).isEqualTo("subscription-1");
        assertThat(dto.getPaymentsServiceSubscriptionId()).isEqualTo("paddle-1");
        assertThat(dto.getSubscriptionStatus()).isEqualTo(SubscriptionStatus.PAUSED);
        assertThat(dto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(dto.getAccountId()).isEqualTo("account-1");
    }

    @Test
    void should_convert_a_null_subscription_entity_to_null() {
        SubscriptionDto mappedNullSubscription = entityConverter.map(null);

        assertThat(mappedNullSubscription).isNull();
    }
}

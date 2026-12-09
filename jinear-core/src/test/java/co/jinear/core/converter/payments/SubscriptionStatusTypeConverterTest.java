package co.jinear.core.converter.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.SubscriptionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionStatusTypeConverterTest extends BaseTest {

    private final SubscriptionStatusTypeConverter converter = new SubscriptionStatusTypeConverter();

    @ParameterizedTest
    @EnumSource(SubscriptionStatus.class)
    void should_round_trip_every_status_through_its_database_value(SubscriptionStatus status) {
        Integer databaseValue = converter.convertToDatabaseColumn(status);

        assertThat(databaseValue).isEqualTo(status.getValue());
        SubscriptionStatus convertedStatus = converter.convertToEntityAttribute(databaseValue);

        assertThat(convertedStatus).isEqualTo(status);
    }

    @Test
    void should_convert_a_null_status_to_a_null_database_value() {
        Integer databaseValueOfNullStatus = converter.convertToDatabaseColumn(null);

        assertThat(databaseValueOfNullStatus).isNull();
    }

    @Test
    void should_convert_an_unknown_database_value_to_null() {
        SubscriptionStatus statusOfUnknownValue = converter.convertToEntityAttribute(999);

        assertThat(statusOfUnknownValue).isNull();
    }
}

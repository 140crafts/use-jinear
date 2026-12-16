package co.jinear.core.converter.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceFlagTypeConverterTest extends BaseTest {

    private final InstanceFlagTypeConverter converter = new InstanceFlagTypeConverter();

    @ParameterizedTest
    @EnumSource(InstanceFlagType.class)
    void should_round_trip_every_flag_type_through_its_database_value(InstanceFlagType instanceFlagType) {
        Integer databaseValue = converter.convertToDatabaseColumn(instanceFlagType);

        assertThat(databaseValue).isEqualTo(instanceFlagType.getValue());
        InstanceFlagType convertedFlagType = converter.convertToEntityAttribute(databaseValue);

        assertThat(convertedFlagType).isEqualTo(instanceFlagType);
    }

    @Test
    void should_convert_a_null_type_to_a_null_database_value() {
        Integer databaseValueOfNullType = converter.convertToDatabaseColumn(null);

        assertThat(databaseValueOfNullType).isNull();
    }

    @Test
    void should_convert_an_unknown_database_value_to_null() {
        InstanceFlagType flagTypeOfUnknownValue = converter.convertToEntityAttribute(999);

        assertThat(flagTypeOfUnknownValue).isNull();
    }
}

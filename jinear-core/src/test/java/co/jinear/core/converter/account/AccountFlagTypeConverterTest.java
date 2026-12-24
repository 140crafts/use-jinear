package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class AccountFlagTypeConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 999;

    private final AccountFlagTypeConverter accountFlagTypeConverter = new AccountFlagTypeConverter();

    @ParameterizedTest
    @EnumSource(AccountFlagType.class)
    void should_round_trip_every_flag_type_through_its_database_value(AccountFlagType accountFlagType) {
        Integer databaseValue = accountFlagTypeConverter.convertToDatabaseColumn(accountFlagType);
        AccountFlagType convertedFlagType = accountFlagTypeConverter.convertToEntityAttribute(databaseValue);

        assertThat(databaseValue).isEqualTo(accountFlagType.getValue());
        assertThat(convertedFlagType).isEqualTo(accountFlagType);
    }

    @Test
    void should_convert_null_to_null_in_both_directions() {
        assertThat(accountFlagTypeConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(accountFlagTypeConverter.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void should_convert_an_unknown_database_value_to_null() {
        assertThat(accountFlagTypeConverter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE)).isNull();
    }
}

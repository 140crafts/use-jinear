package co.jinear.core.converter.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.oauth.OauthClientRegistrationType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OauthClientRegistrationTypeConverterTest extends BaseTest {

    private final OauthClientRegistrationTypeConverter oauthClientRegistrationTypeConverter = new OauthClientRegistrationTypeConverter();

    @Test
    void should_convert_every_type_to_its_column_value() {
        assertThat(oauthClientRegistrationTypeConverter.convertToDatabaseColumn(OauthClientRegistrationType.DCR)).isEqualTo(0);
        assertThat(oauthClientRegistrationTypeConverter.convertToDatabaseColumn(OauthClientRegistrationType.CIMD)).isEqualTo(1);
        assertThat(oauthClientRegistrationTypeConverter.convertToDatabaseColumn(OauthClientRegistrationType.STATIC)).isEqualTo(2);
    }

    @Test
    void should_convert_a_column_value_back_to_its_type() {
        assertThat(oauthClientRegistrationTypeConverter.convertToEntityAttribute(0)).isEqualTo(OauthClientRegistrationType.DCR);
        assertThat(oauthClientRegistrationTypeConverter.convertToEntityAttribute(1)).isEqualTo(OauthClientRegistrationType.CIMD);
        assertThat(oauthClientRegistrationTypeConverter.convertToEntityAttribute(2)).isEqualTo(OauthClientRegistrationType.STATIC);
    }

    @Test
    void should_convert_null_to_null_in_the_database_direction() {
        Integer column = oauthClientRegistrationTypeConverter.convertToDatabaseColumn(null);

        assertThat(column).isNull();
    }

    @Test
    void should_convert_an_unknown_column_value_to_null() {
        OauthClientRegistrationType type = oauthClientRegistrationTypeConverter.convertToEntityAttribute(99);

        assertThat(type).isNull();
    }
}

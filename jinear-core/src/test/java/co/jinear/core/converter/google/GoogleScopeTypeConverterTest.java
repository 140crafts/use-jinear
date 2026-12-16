package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.google.GoogleScopeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleScopeTypeConverterTest extends BaseTest {

    private GoogleScopeTypeConverter googleScopeTypeConverter;

    @BeforeEach
    void setUp() {
        googleScopeTypeConverter = new GoogleScopeTypeConverter();
    }

    @Test
    void should_convert_every_scope_type_to_its_value_and_back() {
        for (GoogleScopeType type : GoogleScopeType.values()) {
            Integer value = googleScopeTypeConverter.convertToDatabaseColumn(type);
            GoogleScopeType restored = googleScopeTypeConverter.convertToEntityAttribute(value);

            assertThat(value).isEqualTo(type.getValue());
            assertThat(restored).isEqualTo(type);
        }
    }

    @Test
    void should_return_null_when_type_is_null() {
        Integer value = googleScopeTypeConverter.convertToDatabaseColumn(null);

        assertThat(value).isNull();
    }

    @Test
    void should_return_null_when_value_is_unknown() {
        GoogleScopeType type = googleScopeTypeConverter.convertToEntityAttribute(999);

        assertThat(type).isNull();
    }
}

package co.jinear.core.converter.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.integration.IntegrationScopeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationScopeTypeConverterTest extends BaseTest {

    private IntegrationScopeTypeConverter integrationScopeTypeConverter;

    @BeforeEach
    void setUp() {
        integrationScopeTypeConverter = new IntegrationScopeTypeConverter();
    }

    @Test
    void should_convert_every_scope_type_to_its_value_and_back() {
        for (IntegrationScopeType type : IntegrationScopeType.values()) {
            Integer value = integrationScopeTypeConverter.convertToDatabaseColumn(type);
            IntegrationScopeType restored = integrationScopeTypeConverter.convertToEntityAttribute(value);

            assertThat(value).isEqualTo(type.getValue());
            assertThat(restored).isEqualTo(type);
        }
    }

    @Test
    void should_return_null_when_type_is_null() {
        Integer value = integrationScopeTypeConverter.convertToDatabaseColumn(null);

        assertThat(value).isNull();
    }

    @Test
    void should_return_null_when_value_is_unknown() {
        IntegrationScopeType type = integrationScopeTypeConverter.convertToEntityAttribute(999);

        assertThat(type).isNull();
    }
}

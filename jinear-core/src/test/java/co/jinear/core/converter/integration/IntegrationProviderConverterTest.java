package co.jinear.core.converter.integration;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationProviderConverterTest extends BaseTest {

    private IntegrationProviderConverter integrationProviderConverter;

    @BeforeEach
    void setUp() {
        integrationProviderConverter = new IntegrationProviderConverter();
    }

    @Test
    void should_convert_every_provider_to_its_value_and_back() {
        for (IntegrationProvider provider : IntegrationProvider.values()) {
            Integer value = integrationProviderConverter.convertToDatabaseColumn(provider);
            IntegrationProvider restored = integrationProviderConverter.convertToEntityAttribute(value);

            assertThat(value).isEqualTo(provider.getValue());
            assertThat(restored).isEqualTo(provider);
        }
    }

    @Test
    void should_return_null_when_provider_is_null() {
        Integer value = integrationProviderConverter.convertToDatabaseColumn(null);

        assertThat(value).isNull();
    }

    @Test
    void should_return_null_when_value_is_unknown() {
        IntegrationProvider provider = integrationProviderConverter.convertToEntityAttribute(999);

        assertThat(provider).isNull();
    }
}

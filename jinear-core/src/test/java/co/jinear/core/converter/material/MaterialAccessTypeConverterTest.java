package co.jinear.core.converter.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialAccessTypeConverterTest extends BaseTest {

    private final MaterialAccessTypeConverter converter = new MaterialAccessTypeConverter();

    @Test
    void should_convert_every_value_to_its_stored_integer_and_back() {
        for (MaterialAccessType value : MaterialAccessType.values()) {
            Integer stored = converter.convertToDatabaseColumn(value);
            MaterialAccessType restored = converter.convertToEntityAttribute(stored);

            assertThat(stored).isEqualTo(value.getValue());
            assertThat(restored).isEqualTo(value);
        }
    }

    @Test
    void should_convert_null_to_null_for_database_column() {
        Integer stored = converter.convertToDatabaseColumn(null);

        assertThat(stored).isNull();
    }

    @Test
    void should_convert_unknown_integer_to_null() {
        MaterialAccessType restored = converter.convertToEntityAttribute(Integer.MAX_VALUE);

        assertThat(restored).isNull();
    }
}

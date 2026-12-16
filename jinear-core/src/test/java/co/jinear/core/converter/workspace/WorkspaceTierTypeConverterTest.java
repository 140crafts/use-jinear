package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceTierTypeConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 99;

    private final WorkspaceTierTypeConverter converter = new WorkspaceTierTypeConverter();

    @Test
    void should_convert_basic_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceTier.BASIC);

        assertThat(databaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_database_value_of_basic_to_entity_attribute() {
        WorkspaceTier attribute = converter.convertToEntityAttribute(0);

        assertThat(attribute).isEqualTo(WorkspaceTier.BASIC);
    }

    @Test
    void should_convert_pro_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceTier.PRO);

        assertThat(databaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_database_value_of_pro_to_entity_attribute() {
        WorkspaceTier attribute = converter.convertToEntityAttribute(1);

        assertThat(attribute).isEqualTo(WorkspaceTier.PRO);
    }

    @Test
    void should_convert_null_enum_to_null_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_unknown_database_value_to_null_entity_attribute() {
        WorkspaceTier attribute = converter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE);

        assertThat(attribute).isNull();
    }
}

package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectStateTypeConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 99;

    private final ProjectStateTypeConverter converter = new ProjectStateTypeConverter();

    @Test
    void should_convert_archived_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(ProjectStateType.ARCHIVED);

        assertThat(databaseValue).isEqualTo(-1);
    }

    @Test
    void should_convert_database_value_of_archived_to_entity_attribute() {
        ProjectStateType attribute = converter.convertToEntityAttribute(-1);

        assertThat(attribute).isEqualTo(ProjectStateType.ARCHIVED);
    }

    @Test
    void should_convert_active_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(ProjectStateType.ACTIVE);

        assertThat(databaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_database_value_of_active_to_entity_attribute() {
        ProjectStateType attribute = converter.convertToEntityAttribute(0);

        assertThat(attribute).isEqualTo(ProjectStateType.ACTIVE);
    }

    @Test
    void should_convert_null_enum_to_null_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_unknown_database_value_to_null_entity_attribute() {
        ProjectStateType attribute = converter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE);

        assertThat(attribute).isNull();
    }
}

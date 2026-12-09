package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceActivityTypeConverterTest extends BaseTest {

    private static final String UNKNOWN_TYPE_NAME = "TYPE_FROM_A_LATER_RELEASE";

    private final WorkspaceActivityTypeConverter converter = new WorkspaceActivityTypeConverter();

    @Test
    void should_convert_type_to_its_name() {
        String databaseValue = converter.convertToDatabaseColumn(WorkspaceActivityType.TASK_UPDATE_TOPIC);

        assertThat(databaseValue).isEqualTo("TASK_UPDATE_TOPIC");
    }

    @Test
    void should_convert_known_name_to_its_type() {
        WorkspaceActivityType attribute = converter.convertToEntityAttribute("TASK_UPDATE_TOPIC");

        assertThat(attribute).isEqualTo(WorkspaceActivityType.TASK_UPDATE_TOPIC);
    }

    @Test
    void should_convert_name_from_a_later_release_to_null() {
        WorkspaceActivityType attribute = converter.convertToEntityAttribute(UNKNOWN_TYPE_NAME);

        assertThat(attribute).isNull();
    }

    @Test
    void should_convert_null_type_to_null_database_column() {
        String databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_null_name_to_null_entity_attribute() {
        WorkspaceActivityType attribute = converter.convertToEntityAttribute(null);

        assertThat(attribute).isNull();
    }
}

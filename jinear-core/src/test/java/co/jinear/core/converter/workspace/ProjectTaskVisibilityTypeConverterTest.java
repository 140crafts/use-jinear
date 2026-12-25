package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectTaskVisibilityTypeConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 99;

    private final ProjectTaskVisibilityTypeConverter converter = new ProjectTaskVisibilityTypeConverter();

    @Test
    void should_convert_visible_to_all_project_members_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        assertThat(databaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_database_value_of_visible_to_all_project_members_to_entity_attribute() {
        ProjectTaskVisibilityType attribute = converter.convertToEntityAttribute(0);

        assertThat(attribute).isEqualTo(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
    }

    @Test
    void should_convert_owner_assignee_and_admins_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(databaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_database_value_of_owner_assignee_and_admins_to_entity_attribute() {
        ProjectTaskVisibilityType attribute = converter.convertToEntityAttribute(1);

        assertThat(attribute).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
    }

    @Test
    void should_convert_null_enum_to_null_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_unknown_database_value_to_null_entity_attribute() {
        ProjectTaskVisibilityType attribute = converter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE);

        assertThat(attribute).isNull();
    }
}

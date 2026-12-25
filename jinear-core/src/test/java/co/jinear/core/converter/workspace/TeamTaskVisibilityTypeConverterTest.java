package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TeamTaskVisibilityTypeConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 99;

    private final TeamTaskVisibilityTypeConverter converter = new TeamTaskVisibilityTypeConverter();

    @Test
    void should_convert_visible_to_all_team_members_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);

        assertThat(databaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_database_value_of_visible_to_all_team_members_to_entity_attribute() {
        TeamTaskVisibilityType attribute = converter.convertToEntityAttribute(0);

        assertThat(attribute).isEqualTo(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
    }

    @Test
    void should_convert_owner_assignee_and_admins_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(databaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_database_value_of_owner_assignee_and_admins_to_entity_attribute() {
        TeamTaskVisibilityType attribute = converter.convertToEntityAttribute(1);

        assertThat(attribute).isEqualTo(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
    }

    @Test
    void should_convert_null_enum_to_null_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_unknown_database_value_to_null_entity_attribute() {
        TeamTaskVisibilityType attribute = converter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE);

        assertThat(attribute).isNull();
    }
}

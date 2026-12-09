package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceAccountRoleTypeConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 99;

    private final WorkspaceAccountRoleTypeConverter converter = new WorkspaceAccountRoleTypeConverter();

    @Test
    void should_convert_owner_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceAccountRoleType.OWNER);

        assertThat(databaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_database_value_of_owner_to_entity_attribute() {
        WorkspaceAccountRoleType attribute = converter.convertToEntityAttribute(0);

        assertThat(attribute).isEqualTo(WorkspaceAccountRoleType.OWNER);
    }

    @Test
    void should_convert_admin_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceAccountRoleType.ADMIN);

        assertThat(databaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_database_value_of_admin_to_entity_attribute() {
        WorkspaceAccountRoleType attribute = converter.convertToEntityAttribute(1);

        assertThat(attribute).isEqualTo(WorkspaceAccountRoleType.ADMIN);
    }

    @Test
    void should_convert_member_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceAccountRoleType.MEMBER);

        assertThat(databaseValue).isEqualTo(2);
    }

    @Test
    void should_convert_database_value_of_member_to_entity_attribute() {
        WorkspaceAccountRoleType attribute = converter.convertToEntityAttribute(2);

        assertThat(attribute).isEqualTo(WorkspaceAccountRoleType.MEMBER);
    }

    @Test
    void should_convert_guest_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceAccountRoleType.GUEST);

        assertThat(databaseValue).isEqualTo(3);
    }

    @Test
    void should_convert_database_value_of_guest_to_entity_attribute() {
        WorkspaceAccountRoleType attribute = converter.convertToEntityAttribute(3);

        assertThat(attribute).isEqualTo(WorkspaceAccountRoleType.GUEST);
    }

    @Test
    void should_convert_null_enum_to_null_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_unknown_database_value_to_null_entity_attribute() {
        WorkspaceAccountRoleType attribute = converter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE);

        assertThat(attribute).isNull();
    }
}

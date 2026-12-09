package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInvitationStatusConverterTest extends BaseTest {

    private static final Integer UNKNOWN_DATABASE_VALUE = 99;

    private final WorkspaceInvitationStatusConverter converter = new WorkspaceInvitationStatusConverter();

    @Test
    void should_convert_waiting_for_answer_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER);

        assertThat(databaseValue).isEqualTo(0);
    }

    @Test
    void should_convert_database_value_of_waiting_for_answer_to_entity_attribute() {
        WorkspaceInvitationStatusType attribute = converter.convertToEntityAttribute(0);

        assertThat(attribute).isEqualTo(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER);
    }

    @Test
    void should_convert_accepted_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceInvitationStatusType.ACCEPTED);

        assertThat(databaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_database_value_of_accepted_to_entity_attribute() {
        WorkspaceInvitationStatusType attribute = converter.convertToEntityAttribute(1);

        assertThat(attribute).isEqualTo(WorkspaceInvitationStatusType.ACCEPTED);
    }

    @Test
    void should_convert_declined_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceInvitationStatusType.DECLINED);

        assertThat(databaseValue).isEqualTo(2);
    }

    @Test
    void should_convert_database_value_of_declined_to_entity_attribute() {
        WorkspaceInvitationStatusType attribute = converter.convertToEntityAttribute(2);

        assertThat(attribute).isEqualTo(WorkspaceInvitationStatusType.DECLINED);
    }

    @Test
    void should_convert_timed_out_to_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(WorkspaceInvitationStatusType.TIMED_OUT);

        assertThat(databaseValue).isEqualTo(3);
    }

    @Test
    void should_convert_database_value_of_timed_out_to_entity_attribute() {
        WorkspaceInvitationStatusType attribute = converter.convertToEntityAttribute(3);

        assertThat(attribute).isEqualTo(WorkspaceInvitationStatusType.TIMED_OUT);
    }

    @Test
    void should_convert_null_enum_to_null_database_column() {
        Integer databaseValue = converter.convertToDatabaseColumn(null);

        assertThat(databaseValue).isNull();
    }

    @Test
    void should_convert_unknown_database_value_to_null_entity_attribute() {
        WorkspaceInvitationStatusType attribute = converter.convertToEntityAttribute(UNKNOWN_DATABASE_VALUE);

        assertThat(attribute).isNull();
    }
}

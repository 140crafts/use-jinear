package co.jinear.core.workspace;

import co.jinear.core.converter.workspace.WorkspaceActivityTypeConverter;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceActivityTypeConverterTest {

    private final WorkspaceActivityTypeConverter converter = new WorkspaceActivityTypeConverter();

    @Test
    void aTypeIsStoredWithItsName() {
        assertThat(converter.convertToDatabaseColumn(WorkspaceActivityType.TASK_UPDATE_TOPIC)).isEqualTo("TASK_UPDATE_TOPIC");
    }

    @Test
    void aKnownNameIsReadAsItsType() {
        assertThat(converter.convertToEntityAttribute("TASK_UPDATE_TOPIC")).isEqualTo(WorkspaceActivityType.TASK_UPDATE_TOPIC);
    }

    @Test
    void aNameFromALaterReleaseIsReadAsNull() {
        assertThat(converter.convertToEntityAttribute("TYPE_FROM_A_LATER_RELEASE")).isNull();
    }

    @Test
    void nullStaysNull() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}

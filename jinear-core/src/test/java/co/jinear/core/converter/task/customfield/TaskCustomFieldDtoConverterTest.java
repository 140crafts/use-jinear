package co.jinear.core.converter.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldDtoConverterTest extends BaseTest {

    private TaskCustomFieldDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(TaskCustomFieldDtoConverter.class);
    }

    @Test
    void should_map_field() {
        TaskCustomField field = new TaskCustomField();
        field.setTaskCustomFieldId("field-1");
        field.setWorkspaceId("workspace-1");
        field.setProjectId("project-1");
        field.setName("Points");
        field.setDescription("Story points");
        field.setFieldType(TaskCustomFieldType.NUMBER);
        field.setOrder(3);
        field.setAllowMultipleValues(false);
        field.setMembersCanAddOptions(false);
        field.setMaxDecimalPlaces(2);
        field.setRequired(true);
        field.setShowOnCard(true);
        field.setIcon(AppIconEnumType.ROCKET);
        field.setIconColor("2863d9");

        TaskCustomFieldDto dto = converter.map(field);

        assertThat(dto.getTaskCustomFieldId()).isEqualTo("field-1");
        assertThat(dto.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(dto.getProjectId()).isEqualTo("project-1");
        assertThat(dto.getName()).isEqualTo("Points");
        assertThat(dto.getDescription()).isEqualTo("Story points");
        assertThat(dto.getFieldType()).isEqualTo(TaskCustomFieldType.NUMBER);
        assertThat(dto.getOrder()).isEqualTo(3);
        assertThat(dto.getAllowMultipleValues()).isFalse();
        assertThat(dto.getMembersCanAddOptions()).isFalse();
        assertThat(dto.getMaxDecimalPlaces()).isEqualTo(2);
        assertThat(dto.getRequired()).isTrue();
        assertThat(dto.getShowOnCard()).isTrue();
        assertThat(dto.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(dto.getIconColor()).isEqualTo("2863d9");
        assertThat(dto.getActiveOptions()).isNull();
    }

    @Test
    void should_map_option() {
        TaskCustomFieldOption option = new TaskCustomFieldOption();
        option.setTaskCustomFieldOptionId("option-1");
        option.setTaskCustomFieldId("field-1");
        option.setLabel("Large");
        option.setColor("FFAA00");
        option.setOrder(2);
        option.setPassiveId("passive-1");

        TaskCustomFieldOptionDto dto = converter.map(option);

        assertThat(dto.getTaskCustomFieldOptionId()).isEqualTo("option-1");
        assertThat(dto.getTaskCustomFieldId()).isEqualTo("field-1");
        assertThat(dto.getLabel()).isEqualTo("Large");
        assertThat(dto.getColor()).isEqualTo("FFAA00");
        assertThat(dto.getOrder()).isEqualTo(2);
        assertThat(dto.getPassiveId()).isEqualTo("passive-1");
    }
}

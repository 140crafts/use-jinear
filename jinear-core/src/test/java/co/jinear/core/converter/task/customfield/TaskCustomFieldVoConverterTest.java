package co.jinear.core.converter.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldUpdateRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TaskCustomFieldVoConverterTest extends BaseTest {

    private TaskCustomFieldVoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(TaskCustomFieldVoConverter.class);
    }

    @Test
    void should_map_initialize_request_with_scope() {
        TaskCustomFieldOptionRequest optionRequest = new TaskCustomFieldOptionRequest();
        optionRequest.setLabel("S");
        optionRequest.setColor("FFAA00");
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Size");
        request.setDescription("T-shirt size");
        request.setFieldType(TaskCustomFieldType.SELECT);
        request.setAllowMultipleValues(true);
        request.setMembersCanAddOptions(true);
        request.setMaxDecimalPlaces(2);
        request.setRequired(true);
        request.setShowOnCard(true);
        request.setIcon(AppIconEnumType.TAG);
        request.setIconColor("2863d9");
        request.setInitialOptions(List.of(optionRequest));

        TaskCustomFieldInitializeVo vo = converter.map(request, "workspace-1", "project-1");

        assertThat(vo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(vo.getProjectId()).isEqualTo("project-1");
        assertThat(vo.getName()).isEqualTo("Size");
        assertThat(vo.getDescription()).isEqualTo("T-shirt size");
        assertThat(vo.getFieldType()).isEqualTo(TaskCustomFieldType.SELECT);
        assertThat(vo.getAllowMultipleValues()).isTrue();
        assertThat(vo.getMembersCanAddOptions()).isTrue();
        assertThat(vo.getMaxDecimalPlaces()).isEqualTo(2);
        assertThat(vo.getRequired()).isTrue();
        assertThat(vo.getShowOnCard()).isTrue();
        assertThat(vo.getIcon()).isEqualTo(AppIconEnumType.TAG);
        assertThat(vo.getIconColor()).isEqualTo("2863d9");
        assertThat(vo.getInitialOptions()).extracting(TaskCustomFieldOptionVo::getLabel, TaskCustomFieldOptionVo::getColor).containsExactly(tuple("S", "FFAA00"));
    }

    @Test
    void should_map_initialize_request_with_workspace_scope_when_project_is_null() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Client");
        request.setFieldType(TaskCustomFieldType.TEXT);

        TaskCustomFieldInitializeVo vo = converter.map(request, "workspace-1", null);

        assertThat(vo.getProjectId()).isNull();
        assertThat(vo.getInitialOptions()).isNull();
    }

    @Test
    void should_map_update_request_with_field_id() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName("Renamed");
        request.setDescription("Description");
        request.setMembersCanAddOptions(true);
        request.setMaxDecimalPlaces(1);
        request.setRequired(true);
        request.setShowOnCard(false);
        request.setIcon(AppIconEnumType.FLAG);
        request.setIconColor("d9453b");

        TaskCustomFieldUpdateVo vo = converter.map(request, "field-1");

        assertThat(vo.getTaskCustomFieldId()).isEqualTo("field-1");
        assertThat(vo.getName()).isEqualTo("Renamed");
        assertThat(vo.getDescription()).isEqualTo("Description");
        assertThat(vo.getMembersCanAddOptions()).isTrue();
        assertThat(vo.getMaxDecimalPlaces()).isEqualTo(1);
        assertThat(vo.getRequired()).isTrue();
        assertThat(vo.getShowOnCard()).isFalse();
        assertThat(vo.getIcon()).isEqualTo(AppIconEnumType.FLAG);
        assertThat(vo.getIconColor()).isEqualTo("d9453b");
    }

    @Test
    void should_map_option_request() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Large");
        request.setColor("00FF00");

        TaskCustomFieldOptionVo vo = converter.map(request);

        assertThat(vo.getLabel()).isEqualTo("Large");
        assertThat(vo.getColor()).isEqualTo("00FF00");
    }

    @Test
    void should_map_value_request_with_field_id() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("text");
        request.setNumberValue(new BigDecimal("1.5"));
        request.setDateValue(LocalDate.of(2026, 12, 1));
        request.setBooleanValue(true);
        request.setOptionIds(List.of("option-1"));
        request.setAccountIds(List.of("account-1"));

        TaskCustomFieldValueVo vo = converter.map(request, "field-1");

        assertThat(vo.getTaskCustomFieldId()).isEqualTo("field-1");
        assertThat(vo.getTextValue()).isEqualTo("text");
        assertThat(vo.getNumberValue()).isEqualByComparingTo("1.5");
        assertThat(vo.getDateValue()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(vo.getBooleanValue()).isTrue();
        assertThat(vo.getOptionIds()).containsExactly("option-1");
        assertThat(vo.getAccountIds()).containsExactly("account-1");
    }

    @Test
    void should_map_initialize_value_request_and_list() {
        TaskInitializeCustomFieldValueRequest first = new TaskInitializeCustomFieldValueRequest();
        first.setTaskCustomFieldId("field-1");
        first.setTextValue("Acme");
        TaskInitializeCustomFieldValueRequest second = new TaskInitializeCustomFieldValueRequest();
        second.setTaskCustomFieldId("field-2");
        second.setBooleanValue(false);

        List<TaskCustomFieldValueVo> vos = converter.mapAll(List.of(first, second));

        assertThat(vos)
                .extracting(TaskCustomFieldValueVo::getTaskCustomFieldId, TaskCustomFieldValueVo::getTextValue, TaskCustomFieldValueVo::getBooleanValue)
                .containsExactly(tuple("field-1", "Acme", null), tuple("field-2", null, false));
    }
}

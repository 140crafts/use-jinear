package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.repository.task.TaskCustomFieldRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskCustomFieldRetrieveServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private TaskCustomFieldRepository taskCustomFieldRepository;
    @Mock
    private TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;

    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    @BeforeEach
    void setUp() {
        taskCustomFieldRetrieveService = new TaskCustomFieldRetrieveService(
                taskCustomFieldRepository,
                taskCustomFieldOptionRetrieveService,
                Mappers.getMapper(TaskCustomFieldDtoConverter.class)
        );
    }

    @Test
    void should_retrieve_active_known_type_entity() {
        TaskCustomField field = field("field-1", "Size", TaskCustomFieldType.SELECT);
        when(taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("field-1")).thenReturn(Optional.of(field));

        TaskCustomField result = taskCustomFieldRetrieveService.retrieveActiveKnownTypeEntity("field-1");

        assertThat(result).isSameAs(field);
    }

    @Test
    void should_throw_not_found_when_field_is_deleted_or_unknown() {
        when(taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("field-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskCustomFieldRetrieveService.retrieveActiveKnownTypeEntity("field-1"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_throw_not_found_when_field_has_type_from_a_later_release() {
        when(taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("field-1")).thenReturn(Optional.of(field("field-1", "Later", null)));

        assertThatThrownBy(() -> taskCustomFieldRetrieveService.retrieveActiveKnownTypeEntity("field-1"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_field_dto_with_its_active_options() {
        when(taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("field-1")).thenReturn(Optional.of(field("field-1", "Size", TaskCustomFieldType.SELECT)));
        TaskCustomFieldOptionDto optionDto = new TaskCustomFieldOptionDto();
        optionDto.setTaskCustomFieldOptionId("option-1");
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(List.of("field-1"))).thenReturn(Map.of("field-1", List.of(optionDto)));

        TaskCustomFieldDto result = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions("field-1");

        assertThat(result.getTaskCustomFieldId()).isEqualTo("field-1");
        assertThat(result.getName()).isEqualTo("Size");
        assertThat(result.getFieldType()).isEqualTo(TaskCustomFieldType.SELECT);
        assertThat(result.getActiveOptions()).containsExactly(optionDto);
    }

    @Test
    void should_fill_empty_options_when_field_has_no_options() {
        when(taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("field-1")).thenReturn(Optional.of(field("field-1", "Client", TaskCustomFieldType.TEXT)));
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(List.of("field-1"))).thenReturn(Map.of());

        TaskCustomFieldDto result = taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions("field-1");

        assertThat(result.getActiveOptions()).isEmpty();
    }

    @Test
    void should_retrieve_workspace_fields_only_and_leave_out_unknown_types() {
        when(taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID)).thenReturn(List.of(
                field("a", "A", TaskCustomFieldType.TEXT),
                field("later", "Later", null),
                field("b", "B", TaskCustomFieldType.NUMBER)));
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(List.of("a", "b"))).thenReturn(Map.of());

        List<TaskCustomFieldDto> result = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID);

        assertThat(result).extracting(TaskCustomFieldDto::getTaskCustomFieldId).containsExactly("a", "b");
        Mockito.verify(taskCustomFieldRepository, Mockito.never()).findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_retrieve_workspace_fields_before_project_fields_combined() {
        when(taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID)).thenReturn(List.of(field("workspace-field", "Client", TaskCustomFieldType.TEXT)));
        when(taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, PROJECT_ID)).thenReturn(List.of(field("project-field", "Size", TaskCustomFieldType.SELECT)));
        TaskCustomFieldOptionDto optionDto = new TaskCustomFieldOptionDto();
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(List.of("workspace-field", "project-field"))).thenReturn(Map.of("project-field", List.of(optionDto)));

        List<TaskCustomFieldDto> result = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID);

        assertThat(result).extracting(TaskCustomFieldDto::getTaskCustomFieldId).containsExactly("workspace-field", "project-field");
        assertThat(result.get(0).getActiveOptions()).isEmpty();
        assertThat(result.get(1).getActiveOptions()).containsExactly(optionDto);
    }

    @Test
    void should_retrieve_empty_list_when_scope_has_no_fields() {
        when(taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID)).thenReturn(List.of());
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(List.<String>of())).thenReturn(Map.of());

        List<TaskCustomFieldDto> result = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_count_workspace_scope_fields_when_project_is_null() {
        when(taskCustomFieldRepository.countAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(3L);

        long count = taskCustomFieldRetrieveService.countActiveFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, null);

        assertThat(count).isEqualTo(3L);
        verify(taskCustomFieldRepository, Mockito.never()).countAllByWorkspaceIdAndProjectIdAndPassiveIdIsNull(Mockito.anyString(), Mockito.anyString());
    }

    @Test
    void should_count_project_scope_fields_when_project_is_given() {
        when(taskCustomFieldRepository.countAllByWorkspaceIdAndProjectIdAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID)).thenReturn(4L);

        long count = taskCustomFieldRetrieveService.countActiveFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID);

        assertThat(count).isEqualTo(4L);
    }

    @Test
    void should_give_next_order_after_last_workspace_field() {
        TaskCustomField last = field("last", "Last", TaskCustomFieldType.TEXT);
        last.setOrder(6);
        when(taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID)).thenReturn(Optional.of(last));

        int order = taskCustomFieldRetrieveService.retrieveNextAvailableOrderNoOfWorkspaceOrProjectScope(WORKSPACE_ID, null);

        assertThat(order).isEqualTo(7);
    }

    @Test
    void should_give_next_order_after_last_project_field() {
        TaskCustomField last = field("last", "Last", TaskCustomFieldType.TEXT);
        last.setOrder(1);
        when(taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID, PROJECT_ID)).thenReturn(Optional.of(last));

        int order = taskCustomFieldRetrieveService.retrieveNextAvailableOrderNoOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID);

        assertThat(order).isEqualTo(2);
    }

    @Test
    void should_give_order_zero_when_scope_has_no_field() {
        when(taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID)).thenReturn(Optional.empty());
        when(taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID, PROJECT_ID)).thenReturn(Optional.empty());

        int workspaceOrder = taskCustomFieldRetrieveService.retrieveNextAvailableOrderNoOfWorkspaceOrProjectScope(WORKSPACE_ID, null);
        int projectOrder = taskCustomFieldRetrieveService.retrieveNextAvailableOrderNoOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID);

        assertThat(workspaceOrder).isZero();
        assertThat(projectOrder).isZero();
    }

    @Test
    void should_check_name_in_whole_workspace_when_project_is_null() {
        when(taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "Client")).thenReturn(List.of("field-1"));

        boolean taken = taskCustomFieldRetrieveService.isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(WORKSPACE_ID, null, "Client", null);

        assertThat(taken).isTrue();
        verify(taskCustomFieldRepository, Mockito.never()).findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
    }

    @Test
    void should_check_name_in_workspace_fields_and_project_fields_when_project_is_given() {
        when(taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(WORKSPACE_ID, PROJECT_ID, "Client")).thenReturn(List.of("field-1"));

        boolean taken = taskCustomFieldRetrieveService.isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(WORKSPACE_ID, PROJECT_ID, "Client", null);

        assertThat(taken).isTrue();
    }

    @Test
    void should_not_count_excluded_field_as_taking_the_name() {
        when(taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "Client")).thenReturn(List.of("field-1"));

        boolean taken = taskCustomFieldRetrieveService.isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(WORKSPACE_ID, null, "Client", "field-1");

        assertThat(taken).isFalse();
    }

    @Test
    void should_count_another_field_as_taking_the_name_even_when_the_excluded_field_has_it_too() {
        when(taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "Client")).thenReturn(List.of("field-1", "field-2"));

        boolean taken = taskCustomFieldRetrieveService.isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(WORKSPACE_ID, null, "Client", "field-1");

        assertThat(taken).isTrue();
    }

    @Test
    void should_not_find_name_taken_when_no_field_has_it() {
        when(taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "Client")).thenReturn(List.of());

        boolean taken = taskCustomFieldRetrieveService.isNameTakenIgnoringCaseByAnotherFieldInTheSameProjectList(WORKSPACE_ID, null, "Client", null);

        assertThat(taken).isFalse();
    }

    private TaskCustomField field(String fieldId, String name, TaskCustomFieldType type) {
        TaskCustomField field = new TaskCustomField();
        field.setTaskCustomFieldId(fieldId);
        field.setWorkspaceId(WORKSPACE_ID);
        field.setName(name);
        field.setFieldType(type);
        field.setOrder(0);
        return field;
    }
}

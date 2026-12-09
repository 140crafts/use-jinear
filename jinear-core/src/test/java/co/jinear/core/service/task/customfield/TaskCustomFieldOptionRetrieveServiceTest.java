package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.repository.task.TaskCustomFieldOptionRepository;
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
import static org.mockito.Mockito.when;

class TaskCustomFieldOptionRetrieveServiceTest extends BaseTest {

    @Mock
    private TaskCustomFieldOptionRepository taskCustomFieldOptionRepository;

    private TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;

    @BeforeEach
    void setUp() {
        taskCustomFieldOptionRetrieveService = new TaskCustomFieldOptionRetrieveService(
                taskCustomFieldOptionRepository,
                Mappers.getMapper(TaskCustomFieldDtoConverter.class)
        );
    }

    @Test
    void should_retrieve_active_entity() {
        TaskCustomFieldOption option = option("option-1", "field-1", "S", 0);
        when(taskCustomFieldOptionRepository.findByTaskCustomFieldOptionIdAndPassiveIdIsNull("option-1")).thenReturn(Optional.of(option));

        TaskCustomFieldOption result = taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-1");

        assertThat(result).isSameAs(option);
    }

    @Test
    void should_throw_not_found_when_option_is_deleted_or_unknown() {
        when(taskCustomFieldOptionRepository.findByTaskCustomFieldOptionIdAndPassiveIdIsNull("option-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-1"))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> taskCustomFieldOptionRetrieveService.retrieveActiveOption("option-1"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_option_as_dto() {
        TaskCustomFieldOption option = option("option-1", "field-1", "S", 3);
        option.setColor("FFAA00");
        when(taskCustomFieldOptionRepository.findByTaskCustomFieldOptionIdAndPassiveIdIsNull("option-1")).thenReturn(Optional.of(option));

        TaskCustomFieldOptionDto dto = taskCustomFieldOptionRetrieveService.retrieveActiveOption("option-1");

        assertThat(dto.getTaskCustomFieldOptionId()).isEqualTo("option-1");
        assertThat(dto.getTaskCustomFieldId()).isEqualTo("field-1");
        assertThat(dto.getLabel()).isEqualTo("S");
        assertThat(dto.getColor()).isEqualTo("FFAA00");
        assertThat(dto.getOrder()).isEqualTo(3);
    }

    @Test
    void should_group_active_options_by_field_id_keeping_order() {
        List<String> fieldIds = List.of("field-1", "field-2");
        when(taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdInAndPassiveIdIsNullOrderByOrderAsc(fieldIds)).thenReturn(List.of(
                option("o1", "field-1", "S", 0),
                option("o2", "field-2", "X", 0),
                option("o3", "field-1", "M", 1)));

        Map<String, List<TaskCustomFieldOptionDto>> grouped = taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(fieldIds);

        assertThat(grouped).containsOnlyKeys("field-1", "field-2");
        assertThat(grouped.get("field-1")).extracting(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId).containsExactly("o1", "o3");
        assertThat(grouped.get("field-2")).extracting(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId).containsExactly("o2");
    }

    @Test
    void should_return_empty_map_without_query_when_no_field_ids_are_given() {
        Map<String, List<TaskCustomFieldOptionDto>> grouped = taskCustomFieldOptionRetrieveService.retrieveActiveOptionsGroupedByFieldId(List.of());

        assertThat(grouped).isEmpty();
        Mockito.verifyNoInteractions(taskCustomFieldOptionRepository);
    }

    @Test
    void should_count_active_options_of_field() {
        when(taskCustomFieldOptionRepository.countAllByTaskCustomFieldIdAndPassiveIdIsNull("field-1")).thenReturn(5L);

        long count = taskCustomFieldOptionRetrieveService.countActiveOptionsOfField("field-1");

        assertThat(count).isEqualTo(5L);
    }

    @Test
    void should_give_next_order_after_last_option() {
        when(taskCustomFieldOptionRepository.findFirstByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderDesc("field-1")).thenReturn(Optional.of(option("o1", "field-1", "S", 4)));

        int order = taskCustomFieldOptionRetrieveService.retrieveNextAvailableOrderNoOfFieldOptions("field-1");

        assertThat(order).isEqualTo(5);
    }

    @Test
    void should_give_order_zero_when_field_has_no_option() {
        when(taskCustomFieldOptionRepository.findFirstByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderDesc("field-1")).thenReturn(Optional.empty());

        int order = taskCustomFieldOptionRetrieveService.retrieveNextAvailableOrderNoOfFieldOptions("field-1");

        assertThat(order).isZero();
    }

    @Test
    void should_find_label_taken_by_another_option() {
        when(taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase("field-1", "Medium")).thenReturn(List.of("option-1"));

        boolean taken = taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField("field-1", "Medium", null);

        assertThat(taken).isTrue();
    }

    @Test
    void should_not_find_label_taken_by_the_excluded_option_itself() {
        when(taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase("field-1", "Medium")).thenReturn(List.of("option-1"));

        boolean taken = taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField("field-1", "Medium", "option-1");

        assertThat(taken).isFalse();
    }

    @Test
    void should_not_find_label_taken_when_no_option_has_it() {
        when(taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase("field-1", "Medium")).thenReturn(List.of());

        boolean taken = taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField("field-1", "Medium", null);

        assertThat(taken).isFalse();
    }

    private TaskCustomFieldOption option(String optionId, String fieldId, String label, int order) {
        TaskCustomFieldOption option = new TaskCustomFieldOption();
        option.setTaskCustomFieldOptionId(optionId);
        option.setTaskCustomFieldId(fieldId);
        option.setLabel(label);
        option.setOrder(order);
        return option;
    }
}

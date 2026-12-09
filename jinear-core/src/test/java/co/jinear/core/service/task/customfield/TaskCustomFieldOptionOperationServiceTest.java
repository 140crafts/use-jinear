package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.repository.task.TaskCustomFieldOptionRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskCustomFieldOptionOperationServiceTest extends BaseTest {

    private static final String FIELD_ID = "field-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskCustomFieldOptionRepository taskCustomFieldOptionRepository;
    @Mock
    private TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    @Mock
    private PassiveService passiveService;

    private TaskCustomFieldOptionOperationService taskCustomFieldOptionOperationService;

    @BeforeEach
    void setUp() {
        taskCustomFieldOptionOperationService = new TaskCustomFieldOptionOperationService(
                taskCustomFieldOptionRepository,
                taskCustomFieldOptionRetrieveService,
                Mappers.getMapper(TaskCustomFieldDtoConverter.class),
                passiveService
        );
    }

    @Test
    void should_initialize_option_with_trimmed_label_blank_color_as_null_and_next_order() {
        when(taskCustomFieldOptionRetrieveService.countActiveOptionsOfField(FIELD_ID)).thenReturn(2L);
        when(taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField(FIELD_ID, "Large", null)).thenReturn(false);
        when(taskCustomFieldOptionRetrieveService.retrieveNextAvailableOrderNoOfFieldOptions(FIELD_ID)).thenReturn(2);
        when(taskCustomFieldOptionRepository.saveAndFlush(any(TaskCustomFieldOption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskCustomFieldOptionDto dto = taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, optionVo("  Large  ", "  "));

        ArgumentCaptor<TaskCustomFieldOption> captor = ArgumentCaptor.forClass(TaskCustomFieldOption.class);
        verify(taskCustomFieldOptionRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getTaskCustomFieldId()).isEqualTo(FIELD_ID);
        assertThat(captor.getValue().getLabel()).isEqualTo("Large");
        assertThat(captor.getValue().getColor()).isNull();
        assertThat(captor.getValue().getOrder()).isEqualTo(2);
        assertThat(dto.getLabel()).isEqualTo("Large");
        assertThat(dto.getOrder()).isEqualTo(2);
    }

    @Test
    void should_keep_color_when_initializing_option() {
        when(taskCustomFieldOptionRetrieveService.countActiveOptionsOfField(FIELD_ID)).thenReturn(0L);
        when(taskCustomFieldOptionRetrieveService.retrieveNextAvailableOrderNoOfFieldOptions(FIELD_ID)).thenReturn(0);
        when(taskCustomFieldOptionRepository.saveAndFlush(any(TaskCustomFieldOption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskCustomFieldOptionDto dto = taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, optionVo("Small", "FFAA00"));

        assertThat(dto.getColor()).isEqualTo("FFAA00");
    }

    @Test
    void should_throw_exception_when_field_has_max_option_count() {
        when(taskCustomFieldOptionRetrieveService.countActiveOptionsOfField(FIELD_ID)).thenReturn((long) TaskCustomFieldOptionOperationService.MAX_OPTION_COUNT_OF_FIELD);

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, optionVo("Large", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.max-count-exceeded");

        verify(taskCustomFieldOptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void should_accept_option_when_field_has_one_less_than_max_option_count() {
        when(taskCustomFieldOptionRetrieveService.countActiveOptionsOfField(FIELD_ID)).thenReturn((long) TaskCustomFieldOptionOperationService.MAX_OPTION_COUNT_OF_FIELD - 1);
        when(taskCustomFieldOptionRetrieveService.retrieveNextAvailableOrderNoOfFieldOptions(FIELD_ID)).thenReturn(199);
        when(taskCustomFieldOptionRepository.saveAndFlush(any(TaskCustomFieldOption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskCustomFieldOptionDto dto = taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, optionVo("Last", null));

        assertThat(dto.getOrder()).isEqualTo(199);
    }

    @Test
    void should_throw_exception_when_label_is_taken_while_initializing_option() {
        when(taskCustomFieldOptionRetrieveService.countActiveOptionsOfField(FIELD_ID)).thenReturn(1L);
        when(taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField(FIELD_ID, "Large", null)).thenReturn(true);

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, optionVo(" Large ", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.label-taken");

        verify(taskCustomFieldOptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void should_initialize_options_of_new_field_in_list_order() {
        taskCustomFieldOptionOperationService.initializeOptionsOfNewField(FIELD_ID, List.of(optionVo("S", "111111"), optionVo(" M ", null), optionVo("L", null)));

        ArgumentCaptor<List<TaskCustomFieldOption>> captor = ArgumentCaptor.forClass(List.class);
        verify(taskCustomFieldOptionRepository).saveAllAndFlush(captor.capture());
        assertThat(captor.getValue())
                .extracting(TaskCustomFieldOption::getTaskCustomFieldId, TaskCustomFieldOption::getLabel, TaskCustomFieldOption::getColor, TaskCustomFieldOption::getOrder)
                .containsExactly(
                        org.assertj.core.api.Assertions.tuple(FIELD_ID, "S", "111111", 0),
                        org.assertj.core.api.Assertions.tuple(FIELD_ID, "M", null, 1),
                        org.assertj.core.api.Assertions.tuple(FIELD_ID, "L", null, 2));
    }

    @Test
    void should_save_empty_list_when_new_field_has_no_options() {
        taskCustomFieldOptionOperationService.initializeOptionsOfNewField(FIELD_ID, List.of());

        ArgumentCaptor<List<TaskCustomFieldOption>> captor = ArgumentCaptor.forClass(List.class);
        verify(taskCustomFieldOptionRepository).saveAllAndFlush(captor.capture());
        assertThat(captor.getValue()).isEmpty();
    }

    @Test
    void should_update_label_and_color_of_option() {
        TaskCustomFieldOption option = option("option-1", "Old", 1);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-1")).thenReturn(option);
        when(taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField(FIELD_ID, "New", "option-1")).thenReturn(false);
        when(taskCustomFieldOptionRepository.saveAndFlush(option)).thenReturn(option);

        TaskCustomFieldOptionDto dto = taskCustomFieldOptionOperationService.updateLabelAndColor("option-1", optionVo(" New ", " 00FF00 "));

        assertThat(option.getLabel()).isEqualTo("New");
        assertThat(option.getColor()).isEqualTo("00FF00");
        assertThat(dto.getLabel()).isEqualTo("New");
        assertThat(dto.getOrder()).isEqualTo(1);
    }

    @Test
    void should_clear_color_when_updating_option_with_blank_color() {
        TaskCustomFieldOption option = option("option-1", "Old", 1);
        option.setColor("FFAA00");
        when(taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-1")).thenReturn(option);
        when(taskCustomFieldOptionRepository.saveAndFlush(option)).thenReturn(option);

        taskCustomFieldOptionOperationService.updateLabelAndColor("option-1", optionVo("Old", ""));

        assertThat(option.getColor()).isNull();
    }

    @Test
    void should_throw_exception_when_label_is_taken_by_another_option_while_updating() {
        TaskCustomFieldOption option = option("option-1", "Old", 1);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-1")).thenReturn(option);
        when(taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField(FIELD_ID, "Taken", "option-1")).thenReturn(true);

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.updateLabelAndColor("option-1", optionVo("Taken", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.label-taken");

        verify(taskCustomFieldOptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void should_throw_not_found_when_updating_unknown_option() {
        when(taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-1")).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.updateLabelAndColor("option-1", optionVo("New", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_remove_option_and_renumber_remaining_options() {
        TaskCustomFieldOption removed = option("option-2", "M", 1);
        TaskCustomFieldOption first = option("option-1", "S", 0);
        TaskCustomFieldOption third = option("option-3", "L", 2);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-2")).thenReturn(removed);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");
        when(taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID)).thenReturn(List.of(first, third));

        taskCustomFieldOptionOperationService.removeOptionKeepingTaskValues("option-2", ACCOUNT_ID);

        assertThat(removed.getPassiveId()).isEqualTo("passive-1");
        assertThat(first.getOrder()).isZero();
        assertThat(third.getOrder()).isEqualTo(1);
        InOrder inOrder = Mockito.inOrder(passiveService, taskCustomFieldOptionRepository);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(taskCustomFieldOptionRepository).saveAndFlush(removed);
        inOrder.verify(taskCustomFieldOptionRepository).findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID);
        inOrder.verify(taskCustomFieldOptionRepository).saveAll(List.of(first, third));
    }

    @Test
    void should_throw_not_found_when_removing_unknown_option() {
        when(taskCustomFieldOptionRetrieveService.retrieveActiveEntity("option-2")).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.removeOptionKeepingTaskValues("option-2", ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(passiveService);
    }

    @Test
    void should_reorder_options_by_given_id_list() {
        TaskCustomFieldOption first = option("option-1", "S", 0);
        TaskCustomFieldOption second = option("option-2", "M", 1);
        TaskCustomFieldOption third = option("option-3", "L", 2);
        when(taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID)).thenReturn(List.of(first, second, third));

        taskCustomFieldOptionOperationService.reorderOptionsOfField(FIELD_ID, List.of("option-3", "option-1", "option-2"));

        assertThat(third.getOrder()).isZero();
        assertThat(first.getOrder()).isEqualTo(1);
        assertThat(second.getOrder()).isEqualTo(2);
        verify(taskCustomFieldOptionRepository).saveAll(List.of(third, first, second));
    }

    @Test
    void should_throw_exception_when_reorder_list_misses_an_option() {
        when(taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID)).thenReturn(new ArrayList<>(List.of(option("option-1", "S", 0), option("option-2", "M", 1))));

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.reorderOptionsOfField(FIELD_ID, List.of("option-1")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.reorder-list-mismatch");

        verify(taskCustomFieldOptionRepository, never()).saveAll(any());
    }

    @Test
    void should_throw_exception_when_reorder_list_has_duplicate_id() {
        when(taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID)).thenReturn(List.of(option("option-1", "S", 0), option("option-2", "M", 1)));

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.reorderOptionsOfField(FIELD_ID, List.of("option-1", "option-1")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.reorder-list-mismatch");
    }

    @Test
    void should_throw_exception_when_reorder_list_has_option_of_another_field() {
        when(taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID)).thenReturn(List.of(option("option-1", "S", 0)));

        assertThatThrownBy(() -> taskCustomFieldOptionOperationService.reorderOptionsOfField(FIELD_ID, List.of("option-9")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.option.reorder-list-mismatch");
    }

    private TaskCustomFieldOptionVo optionVo(String label, String color) {
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        vo.setLabel(label);
        vo.setColor(color);
        return vo;
    }

    private TaskCustomFieldOption option(String optionId, String label, int order) {
        TaskCustomFieldOption option = new TaskCustomFieldOption();
        option.setTaskCustomFieldOptionId(optionId);
        option.setTaskCustomFieldId(FIELD_ID);
        option.setLabel(label);
        option.setOrder(order);
        return option;
    }
}

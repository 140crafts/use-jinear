package co.jinear.core.service.task.board.entry;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.PlainTaskBoardEntryDtoConverter;
import co.jinear.core.converter.task.TaskBoardEntryDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.repository.TaskBoardEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.when;

class TaskBoardEntryRetrieveServiceTest extends BaseTest {

    private static final String BOARD_ID = "board-1";
    private static final String ENTRY_ID = "entry-1";

    @Mock
    private TaskBoardEntryRepository taskBoardEntryRepository;
    @Mock
    private TaskBoardEntryDtoConverter taskBoardEntryDtoConverter;
    @Mock
    private PlainTaskBoardEntryDtoConverter plainTaskBoardEntryDtoConverter;

    private TaskBoardEntryRetrieveService taskBoardEntryRetrieveService;

    @BeforeEach
    void setUp() {
        taskBoardEntryRetrieveService = new TaskBoardEntryRetrieveService(
                taskBoardEntryRepository,
                taskBoardEntryDtoConverter,
                plainTaskBoardEntryDtoConverter
        );
    }

    @Test
    void should_return_zero_as_next_order_when_board_is_empty() {
        when(taskBoardEntryRepository.findFirstByTaskBoardIdAndPassiveIdIsNullOrderByOrderDesc(BOARD_ID)).thenReturn(Optional.empty());

        Integer result = taskBoardEntryRetrieveService.retrieveNextOrder(BOARD_ID);

        assertThat(result).isZero();
    }

    @Test
    void should_return_order_after_last_order_as_next_order() {
        TaskBoardEntry last = new TaskBoardEntry();
        last.setOrder(3);
        when(taskBoardEntryRepository.findFirstByTaskBoardIdAndPassiveIdIsNullOrderByOrderDesc(BOARD_ID)).thenReturn(Optional.of(last));

        Integer result = taskBoardEntryRetrieveService.retrieveNextOrder(BOARD_ID);

        assertThat(result).isEqualTo(4);
    }

    @Test
    void should_return_zero_as_last_order_when_board_is_empty() {
        when(taskBoardEntryRepository.findFirstByTaskBoardIdAndPassiveIdIsNullOrderByOrderDesc(BOARD_ID)).thenReturn(Optional.empty());

        Integer result = taskBoardEntryRetrieveService.retrieveLastOrder(BOARD_ID);

        assertThat(result).isZero();
    }

    @Test
    void should_return_order_of_last_entry_as_last_order() {
        TaskBoardEntry last = new TaskBoardEntry();
        last.setOrder(3);
        when(taskBoardEntryRepository.findFirstByTaskBoardIdAndPassiveIdIsNullOrderByOrderDesc(BOARD_ID)).thenReturn(Optional.of(last));

        Integer result = taskBoardEntryRetrieveService.retrieveLastOrder(BOARD_ID);

        assertThat(result).isEqualTo(3);
    }

    @Test
    void should_retrieve_active_entry_entity() {
        TaskBoardEntry entry = new TaskBoardEntry();
        when(taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull(ENTRY_ID)).thenReturn(Optional.of(entry));

        TaskBoardEntry result = taskBoardEntryRetrieveService.retrieveEntity(ENTRY_ID);

        assertThat(result).isSameAs(entry);
    }

    @Test
    void should_throw_exception_when_entry_entity_is_not_found() {
        when(taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull(ENTRY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskBoardEntryRetrieveService.retrieveEntity(ENTRY_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_entry_as_dto() {
        TaskBoardEntry entry = new TaskBoardEntry();
        TaskBoardEntryDto entryDto = new TaskBoardEntryDto();
        when(taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull(ENTRY_ID)).thenReturn(Optional.of(entry));
        when(taskBoardEntryDtoConverter.map(entry)).thenReturn(entryDto);

        TaskBoardEntryDto result = taskBoardEntryRetrieveService.retrieve(ENTRY_ID);

        assertThat(result).isSameAs(entryDto);
    }

    @Test
    void should_throw_exception_when_entry_is_not_found() {
        when(taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull(ENTRY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskBoardEntryRetrieveService.retrieve(ENTRY_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_entry_as_plain_dto() {
        TaskBoardEntry entry = new TaskBoardEntry();
        PlainTaskBoardEntryDto plainDto = new PlainTaskBoardEntryDto();
        when(taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull(ENTRY_ID)).thenReturn(Optional.of(entry));
        when(plainTaskBoardEntryDtoConverter.mapPlain(entry)).thenReturn(plainDto);

        PlainTaskBoardEntryDto result = taskBoardEntryRetrieveService.retrievePlain(ENTRY_ID);

        assertThat(result).isSameAs(plainDto);
    }

    @Test
    void should_throw_exception_when_plain_entry_is_not_found() {
        when(taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull(ENTRY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskBoardEntryRetrieveService.retrievePlain(ENTRY_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_throw_exception_when_task_is_already_on_board() {
        when(taskBoardEntryRepository.findByTaskIdAndTaskBoardIdAndPassiveIdIsNull("task-1", BOARD_ID)).thenReturn(Optional.of(new TaskBoardEntry()));

        assertThatThrownBy(() -> taskBoardEntryRetrieveService.validateNotExists("task-1", BOARD_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.already-exists");
    }

    @Test
    void should_not_throw_exception_when_task_is_not_on_board() {
        when(taskBoardEntryRepository.findByTaskIdAndTaskBoardIdAndPassiveIdIsNull("task-1", BOARD_ID)).thenReturn(Optional.empty());

        assertThatCode(() -> taskBoardEntryRetrieveService.validateNotExists("task-1", BOARD_ID))
                .doesNotThrowAnyException();
    }
}

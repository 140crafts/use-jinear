package co.jinear.core.service.task.board.entry;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.InitializeTaskBoardEntryVoToEntityConverter;
import co.jinear.core.converter.task.TaskBoardEntryDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.model.vo.task.InitializeTaskBoardEntryVo;
import co.jinear.core.repository.TaskBoardEntryRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.board.TaskBoardLockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class TaskBoardEntryOperationServiceTest extends BaseTest {

    private static final String BOARD_ID = "board-1";

    @Mock
    private TaskBoardEntryRetrieveService taskBoardEntryRetrieveService;
    @Mock
    private TaskBoardEntryRepository taskBoardEntryRepository;
    @Mock
    private PassiveService passiveService;
    @Mock
    private TaskBoardLockService taskBoardLockService;
    @Mock
    private InitializeTaskBoardEntryVoToEntityConverter initializeTaskBoardEntryVoToEntityConverter;
    @Mock
    private TaskBoardEntryDtoConverter taskBoardEntryDtoConverter;

    private TaskBoardEntryOperationService taskBoardEntryOperationService;

    @BeforeEach
    void setUp() {
        taskBoardEntryOperationService = new TaskBoardEntryOperationService(
                taskBoardEntryRetrieveService,
                taskBoardEntryRepository,
                initializeTaskBoardEntryVoToEntityConverter,
                taskBoardEntryDtoConverter,
                taskBoardLockService,
                passiveService
        );
    }

    @Test
    void should_take_order_of_entry_above_when_moving_down() {
        board("a", 0, "x", 1, "b", 2, "c", 3);

        taskBoardEntryOperationService.changeFilteredOrder("x", "b", "c");

        Mockito.verify(taskBoardEntryRepository).updateOrderDownward(BOARD_ID, 1, 2);
        assertThat(savedOrder()).isEqualTo(2);
    }

    @Test
    void should_take_order_of_entry_below_when_moving_up() {
        board("a", 0, "b", 1, "c", 2, "x", 3);

        taskBoardEntryOperationService.changeFilteredOrder("x", "a", "b");

        Mockito.verify(taskBoardEntryRepository).updateOrderUpward(BOARD_ID, 3, 1);
        assertThat(savedOrder()).isEqualTo(1);
    }

    @Test
    void should_take_order_zero_when_moving_to_the_top() {
        board("a", 0, "b", 1, "x", 2);

        taskBoardEntryOperationService.changeFilteredOrder("x", "", "a");

        Mockito.verify(taskBoardEntryRepository).updateOrderUpward(BOARD_ID, 2, 0);
        assertThat(savedOrder()).isZero();
    }

    @Test
    void should_take_last_order_when_moving_to_the_bottom() {
        board("a", 0, "x", 1, "b", 2, "c", 3);

        taskBoardEntryOperationService.changeFilteredOrder("x", "c", null);

        Mockito.verify(taskBoardEntryRepository).updateOrderDownward(BOARD_ID, 1, 3);
        assertThat(savedOrder()).isEqualTo(3);
    }

    @Test
    void should_keep_order_when_neighbours_do_not_move_entry() {
        board("a", 0, "x", 1, "b", 2);

        taskBoardEntryOperationService.changeFilteredOrder("x", "a", "b");

        Mockito.verify(taskBoardEntryRepository, never()).updateOrderUpward(Mockito.any(), Mockito.anyInt(), Mockito.anyInt());
        Mockito.verify(taskBoardEntryRepository, never()).updateOrderDownward(Mockito.any(), Mockito.anyInt(), Mockito.anyInt());
        assertThat(savedOrder()).isEqualTo(1);
    }

    @Test
    void should_move_to_last_place_before_entry_turns_passive_when_deleting() {
        board("a", 0, "x", 1, "b", 2, "c", 3);
        when(taskBoardEntryRetrieveService.retrieveLastOrder(BOARD_ID)).thenReturn(3);
        when(passiveService.createUserActionPassive()).thenReturn("passive-1");

        taskBoardEntryOperationService.deleteEntry("x");

        Mockito.verify(taskBoardEntryRepository).updateOrderDownward(BOARD_ID, 1, 3);
        ArgumentCaptor<TaskBoardEntry> captor = ArgumentCaptor.forClass(TaskBoardEntry.class);
        Mockito.verify(taskBoardEntryRepository, Mockito.times(2)).save(captor.capture());
        TaskBoardEntry passive = captor.getAllValues().get(1);
        assertThat(passive.getOrder()).isEqualTo(3);
        assertThat(passive.getPassiveId()).isEqualTo("passive-1");
    }

    @Test
    void should_lock_board_once_and_unlock_it_afterwards_when_moving() {
        board("a", 0, "x", 1, "b", 2, "c", 3);

        taskBoardEntryOperationService.changeFilteredOrder("x", "b", "c");

        InOrder inOrder = Mockito.inOrder(taskBoardLockService, taskBoardEntryRepository);
        inOrder.verify(taskBoardLockService).lockTaskBoardForUpdate(BOARD_ID);
        inOrder.verify(taskBoardEntryRepository).updateOrderDownward(BOARD_ID, 1, 2);
        inOrder.verify(taskBoardLockService).unlockTaskBoardForUpdate(BOARD_ID);
        Mockito.verify(taskBoardLockService, Mockito.times(1)).lockTaskBoardForUpdate(BOARD_ID);
    }

    @Test
    void should_lock_board_once_and_unlock_it_afterwards_when_deleting() {
        board("a", 0, "x", 1, "b", 2);
        when(taskBoardEntryRetrieveService.retrieveLastOrder(BOARD_ID)).thenReturn(2);

        taskBoardEntryOperationService.deleteEntry("x");

        Mockito.verify(taskBoardLockService, Mockito.times(1)).lockTaskBoardForUpdate(BOARD_ID);
        Mockito.verify(taskBoardLockService).unlockTaskBoardForUpdate(BOARD_ID);
    }

    @Test
    void should_unlock_board_when_move_fails() {
        board("a", 0, "x", 1);
        doThrow(new IllegalStateException()).when(taskBoardEntryRepository).updateOrderUpward(BOARD_ID, 1, 0);

        assertThatThrownBy(() -> taskBoardEntryOperationService.changeOrder("x", 0))
                .isInstanceOf(IllegalStateException.class);

        Mockito.verify(taskBoardLockService).unlockTaskBoardForUpdate(BOARD_ID);
    }

    @Test
    void should_not_lock_board_when_entry_to_move_is_not_found() {
        when(taskBoardEntryRetrieveService.retrieveEntity("missing")).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskBoardEntryOperationService.changeOrder("missing", 0))
                .isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(taskBoardLockService, taskBoardEntryRepository);
    }

    @Test
    void should_not_update_other_orders_when_order_is_same() {
        board("a", 0, "x", 1);

        taskBoardEntryOperationService.changeOrder("x", 1);

        Mockito.verify(taskBoardEntryRepository, never()).updateOrderUpward(Mockito.any(), Mockito.anyInt(), Mockito.anyInt());
        Mockito.verify(taskBoardEntryRepository, never()).updateOrderDownward(Mockito.any(), Mockito.anyInt(), Mockito.anyInt());
        assertThat(savedOrder()).isEqualTo(1);
    }

    @Test
    void should_place_new_entry_after_last_order_even_when_board_has_a_gap() {
        InitializeTaskBoardEntryVo vo = initializeVo();
        TaskBoardEntry mapped = new TaskBoardEntry();
        TaskBoardEntry saved = new TaskBoardEntry();
        TaskBoardEntryDto entryDto = new TaskBoardEntryDto();
        when(taskBoardEntryRetrieveService.retrieveNextOrder(BOARD_ID)).thenReturn(4);
        when(initializeTaskBoardEntryVoToEntityConverter.map(vo, 4)).thenReturn(mapped);
        when(taskBoardEntryRepository.save(mapped)).thenReturn(saved);
        when(taskBoardEntryDtoConverter.map(saved)).thenReturn(entryDto);

        TaskBoardEntryDto result = taskBoardEntryOperationService.initialize(vo);

        assertThat(result).isSameAs(entryDto);
        InOrder inOrder = Mockito.inOrder(taskBoardLockService, taskBoardEntryRetrieveService, taskBoardEntryRepository);
        inOrder.verify(taskBoardLockService).lockTaskBoardForUpdate(BOARD_ID);
        inOrder.verify(taskBoardEntryRetrieveService).validateNotExists("task-1", BOARD_ID);
        inOrder.verify(taskBoardEntryRepository).save(mapped);
        inOrder.verify(taskBoardLockService).unlockTaskBoardForUpdate(BOARD_ID);
    }

    @Test
    void should_rethrow_business_exception_and_unlock_when_task_is_already_on_board() {
        InitializeTaskBoardEntryVo vo = initializeVo();
        doThrow(new BusinessException("common.error.already-exists")).when(taskBoardEntryRetrieveService).validateNotExists("task-1", BOARD_ID);

        assertThatThrownBy(() -> taskBoardEntryOperationService.initialize(vo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.already-exists");

        Mockito.verify(taskBoardLockService).unlockTaskBoardForUpdate(BOARD_ID);
        Mockito.verifyNoInteractions(taskBoardEntryRepository);
    }

    @Test
    void should_wrap_unexpected_failure_in_business_exception_and_unlock_when_initializing() {
        InitializeTaskBoardEntryVo vo = initializeVo();
        when(taskBoardEntryRetrieveService.retrieveNextOrder(BOARD_ID)).thenThrow(new IllegalStateException());

        assertThatThrownBy(() -> taskBoardEntryOperationService.initialize(vo))
                .isInstanceOf(BusinessException.class);

        Mockito.verify(taskBoardLockService).unlockTaskBoardForUpdate(BOARD_ID);
    }

    private InitializeTaskBoardEntryVo initializeVo() {
        InitializeTaskBoardEntryVo vo = new InitializeTaskBoardEntryVo();
        vo.setTaskBoardId(BOARD_ID);
        vo.setTaskId("task-1");
        return vo;
    }

    private void board(Object... idsAndOrders) {
        for (int index = 0; index < idsAndOrders.length; index += 2) {
            String taskBoardEntryId = (String) idsAndOrders[index];
            TaskBoardEntry entry = new TaskBoardEntry();
            entry.setTaskBoardEntryId(taskBoardEntryId);
            entry.setTaskBoardId(BOARD_ID);
            entry.setOrder((Integer) idsAndOrders[index + 1]);
            lenient().when(taskBoardEntryRetrieveService.retrieveEntity(taskBoardEntryId)).thenReturn(entry);
        }
        lenient().when(taskBoardEntryRepository.save(Mockito.any(TaskBoardEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Integer savedOrder() {
        ArgumentCaptor<TaskBoardEntry> captor = ArgumentCaptor.forClass(TaskBoardEntry.class);
        Mockito.verify(taskBoardEntryRepository).save(captor.capture());
        return captor.getValue().getOrder();
    }
}

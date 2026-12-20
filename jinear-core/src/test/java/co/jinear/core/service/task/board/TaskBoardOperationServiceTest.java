package co.jinear.core.service.task.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.InitializeTaskListVoToEntityConverter;
import co.jinear.core.converter.task.TaskBoardDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.vo.task.InitializeTaskBoardVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardColorVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardDueDateVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardStateVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardTitleVo;
import co.jinear.core.repository.TaskBoardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TaskBoardOperationServiceTest extends BaseTest {

    private static final String BOARD_ID = "board-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private TaskBoardRepository taskBoardRepository;
    @Mock
    private InitializeTaskListVoToEntityConverter initializeTaskListVoToEntityConverter;
    @Mock
    private TaskBoardDtoConverter taskBoardDtoConverter;
    @Mock
    private TaskBoardRetrieveService taskBoardRetrieveService;
    @Mock
    private TaskBoardActivityService taskBoardActivityService;

    private final TaskBoardDto taskBoardDtoBeforeUpdate = new TaskBoardDto();
    private final TaskBoardDto taskBoardDtoAfterUpdate = new TaskBoardDto();

    private TaskBoardOperationService taskBoardOperationService;

    @BeforeEach
    void setUp() {
        taskBoardOperationService = new TaskBoardOperationService(
                taskBoardRepository,
                initializeTaskListVoToEntityConverter,
                taskBoardDtoConverter,
                taskBoardRetrieveService,
                taskBoardActivityService
        );
    }

    @Test
    void should_save_mapped_board_initialize_activity_and_return_dto_when_initializing() {
        InitializeTaskBoardVo initializeTaskBoardVo = new InitializeTaskBoardVo();
        initializeTaskBoardVo.setOwnerId(ACCOUNT_ID);
        initializeTaskBoardVo.setOwnerSessionId(SESSION_ID);
        TaskBoard mapped = new TaskBoard();
        TaskBoard saved = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(initializeTaskListVoToEntityConverter.map(initializeTaskBoardVo)).thenReturn(mapped);
        when(taskBoardRepository.save(mapped)).thenReturn(saved);
        when(taskBoardDtoConverter.convert(saved)).thenReturn(taskBoardDto);

        TaskBoardDto result = taskBoardOperationService.initializeTaskBoard(initializeTaskBoardVo);

        assertThat(result).isSameAs(taskBoardDto);
        Mockito.verify(taskBoardActivityService).initializeTaskBoardInitializedActivity(ACCOUNT_ID, SESSION_ID, taskBoardDto);
    }

    @Test
    void should_update_due_date_of_board_and_initialize_activity() {
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-05-01T10:00:00Z");
        UpdateTaskBoardDueDateVo vo = new UpdateTaskBoardDueDateVo();
        vo.setTaskBoardId(BOARD_ID);
        vo.setDueDate(dueDate);
        vo.setPerformedBy(ACCOUNT_ID);
        vo.setPerformedBySessionId(SESSION_ID);
        TaskBoard taskBoard = stubBoard();

        taskBoardOperationService.updateDueDate(vo);

        assertThat(savedBoard(taskBoard).getDueDate()).isEqualTo(dueDate);
        Mockito.verify(taskBoardActivityService).initializeTaskBoardDueDateChangedActivity(ACCOUNT_ID, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);
    }

    @Test
    void should_clear_due_date_of_board_when_due_date_is_null() {
        UpdateTaskBoardDueDateVo vo = new UpdateTaskBoardDueDateVo();
        vo.setTaskBoardId(BOARD_ID);
        TaskBoard taskBoard = stubBoard();
        taskBoard.setDueDate(ZonedDateTime.parse("2026-05-01T10:00:00Z"));

        taskBoardOperationService.updateDueDate(vo);

        assertThat(savedBoard(taskBoard).getDueDate()).isNull();
    }

    @Test
    void should_update_title_of_board_and_initialize_activity() {
        UpdateTaskBoardTitleVo vo = new UpdateTaskBoardTitleVo();
        vo.setTaskBoardId(BOARD_ID);
        vo.setTitle("Renamed");
        vo.setPerformedBy(ACCOUNT_ID);
        vo.setPerformedBySessionId(SESSION_ID);
        TaskBoard taskBoard = stubBoard();

        taskBoardOperationService.updateTitle(vo);

        assertThat(savedBoard(taskBoard).getTitle()).isEqualTo("Renamed");
        Mockito.verify(taskBoardActivityService).initializeTaskBoardTitleChangedActivity(ACCOUNT_ID, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);
    }

    @Test
    void should_update_state_of_board_and_initialize_activity() {
        UpdateTaskBoardStateVo vo = new UpdateTaskBoardStateVo();
        vo.setTaskBoardId(BOARD_ID);
        vo.setState(TaskBoardStateType.CLOSED);
        vo.setPerformedBy(ACCOUNT_ID);
        vo.setPerformedBySessionId(SESSION_ID);
        TaskBoard taskBoard = stubBoard();

        taskBoardOperationService.updateState(vo);

        assertThat(savedBoard(taskBoard).getState()).isEqualTo(TaskBoardStateType.CLOSED);
        Mockito.verify(taskBoardActivityService).initializeTaskBoardStateChangedActivity(ACCOUNT_ID, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);
    }

    @Test
    void should_update_color_of_board_and_initialize_activity() {
        UpdateTaskBoardColorVo vo = new UpdateTaskBoardColorVo();
        vo.setTaskBoardId(BOARD_ID);
        vo.setColor("1C7ED6");
        vo.setPerformedBy(ACCOUNT_ID);
        vo.setPerformedBySessionId(SESSION_ID);
        TaskBoard taskBoard = stubBoard();

        taskBoardOperationService.updateColor(vo);

        assertThat(savedBoard(taskBoard).getColor()).isEqualTo("1C7ED6");
        Mockito.verify(taskBoardActivityService).initializeTaskBoardColorChangedActivity(ACCOUNT_ID, SESSION_ID, taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);
    }

    @Test
    void should_not_save_when_board_to_update_is_not_found() {
        UpdateTaskBoardTitleVo vo = new UpdateTaskBoardTitleVo();
        vo.setTaskBoardId(BOARD_ID);
        when(taskBoardRetrieveService.retrieveEntity(BOARD_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskBoardOperationService.updateTitle(vo))
                .isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(taskBoardRepository, taskBoardActivityService);
    }

    private TaskBoard stubBoard() {
        TaskBoard taskBoard = new TaskBoard();
        taskBoard.setTaskBoardId(BOARD_ID);
        when(taskBoardRetrieveService.retrieveEntity(BOARD_ID)).thenReturn(taskBoard);
        when(taskBoardRepository.save(taskBoard)).thenReturn(taskBoard);
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDtoBeforeUpdate, taskBoardDtoAfterUpdate);
        return taskBoard;
    }

    private TaskBoard savedBoard(TaskBoard expected) {
        ArgumentCaptor<TaskBoard> captor = ArgumentCaptor.forClass(TaskBoard.class);
        Mockito.verify(taskBoardRepository).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(expected);
        return captor.getValue();
    }
}

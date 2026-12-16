package co.jinear.core.service.task.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskBoardDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.repository.TaskBoardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TaskBoardRetrieveServiceTest extends BaseTest {

    private static final String BOARD_ID = "board-1";

    @Mock
    private TaskBoardRepository taskBoardRepository;
    @Mock
    private TaskBoardDtoConverter taskBoardDtoConverter;

    private TaskBoardRetrieveService taskBoardRetrieveService;

    @BeforeEach
    void setUp() {
        taskBoardRetrieveService = new TaskBoardRetrieveService(taskBoardRepository, taskBoardDtoConverter);
    }

    @Test
    void should_retrieve_active_board_entity() {
        TaskBoard taskBoard = new TaskBoard();
        when(taskBoardRepository.findByTaskBoardIdAndPassiveIdIsNull(BOARD_ID)).thenReturn(Optional.of(taskBoard));

        TaskBoard result = taskBoardRetrieveService.retrieveEntity(BOARD_ID);

        assertThat(result).isSameAs(taskBoard);
    }

    @Test
    void should_throw_exception_when_board_entity_is_not_found() {
        when(taskBoardRepository.findByTaskBoardIdAndPassiveIdIsNull(BOARD_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskBoardRetrieveService.retrieveEntity(BOARD_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_board_as_dto() {
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(taskBoardRepository.findByTaskBoardIdAndPassiveIdIsNull(BOARD_ID)).thenReturn(Optional.of(taskBoard));
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        TaskBoardDto result = taskBoardRetrieveService.retrieve(BOARD_ID);

        assertThat(result).isSameAs(taskBoardDto);
    }

    @Test
    void should_throw_exception_when_board_is_not_found() {
        when(taskBoardRepository.findByTaskBoardIdAndPassiveIdIsNull(BOARD_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskBoardRetrieveService.retrieve(BOARD_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_all_active_boards_with_ids() {
        TaskBoard firstBoard = new TaskBoard();
        TaskBoard secondBoard = new TaskBoard();
        TaskBoardDto firstDto = new TaskBoardDto();
        TaskBoardDto secondDto = new TaskBoardDto();
        List<String> boardIds = List.of("board-1", "board-2");
        when(taskBoardRepository.findAllByTaskBoardIdInAndPassiveIdIsNull(boardIds)).thenReturn(List.of(firstBoard, secondBoard));
        when(taskBoardDtoConverter.convert(firstBoard)).thenReturn(firstDto);
        when(taskBoardDtoConverter.convert(secondBoard)).thenReturn(secondDto);

        List<TaskBoardDto> result = taskBoardRetrieveService.retrieveAllWithId(boardIds);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_return_empty_list_when_no_board_matches_ids() {
        List<String> boardIds = List.of("board-1");
        when(taskBoardRepository.findAllByTaskBoardIdInAndPassiveIdIsNull(boardIds)).thenReturn(List.of());

        List<TaskBoardDto> result = taskBoardRetrieveService.retrieveAllWithId(boardIds);

        assertThat(result).isEmpty();
    }
}

package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDetailedDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskBoardEntryDtoConverterTest extends BaseTest {

    @Mock
    private TaskDtoConverter taskDtoConverter;
    @Mock
    private TaskBoardDtoConverter taskBoardDtoConverter;

    private TaskBoardEntryDtoConverter taskBoardEntryDtoConverter;

    @BeforeEach
    void setUp() {
        taskBoardEntryDtoConverter = new TaskBoardEntryDtoConverterImpl(taskDtoConverter, taskBoardDtoConverter);
    }

    @Test
    void should_map() {
        Date createdDate = new Date(1000L);
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        TaskBoardEntry entry = entry(createdDate, task, null);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskBoardEntryDto result = taskBoardEntryDtoConverter.map(entry);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getTaskBoardEntryId()).isEqualTo("entry-1");
        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOrder()).isEqualTo(4);
        assertThat(result.getTask()).isSameAs(taskDto);
    }

    @Test
    void should_map_detailed_with_task_and_board() {
        Date createdDate = new Date(1000L);
        Task task = new Task();
        TaskBoard taskBoard = new TaskBoard();
        TaskDto taskDto = new TaskDto();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        TaskBoardEntry entry = entry(createdDate, task, taskBoard);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        TaskBoardEntryDetailedDto result = taskBoardEntryDtoConverter.mapDetailed(entry);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getTaskBoardEntryId()).isEqualTo("entry-1");
        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOrder()).isEqualTo(4);
        assertThat(result.getTask()).isSameAs(taskDto);
        assertThat(result.getTaskBoard()).isSameAs(taskBoardDto);
    }

    @Test
    void should_map_null_to_null() {
        assertThat(taskBoardEntryDtoConverter.map(null)).isNull();
        assertThat(taskBoardEntryDtoConverter.mapDetailed(null)).isNull();
    }

    private TaskBoardEntry entry(Date createdDate, Task task, TaskBoard taskBoard) {
        TaskBoardEntry entry = new TaskBoardEntry();
        entry.setCreatedDate(createdDate);
        entry.setPassiveId("passive-1");
        entry.setTaskBoardEntryId("entry-1");
        entry.setTaskBoardId("board-1");
        entry.setTaskId("task-1");
        entry.setOrder(4);
        entry.setTask(task);
        entry.setTaskBoard(taskBoard);
        return entry;
    }
}

package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskDtoToTaskBoardEntryDtoConverterTest extends BaseTest {

    private TaskDtoToTaskBoardEntryDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new TaskDtoToTaskBoardEntryDtoConverter();
    }

    @Test
    void should_convert_task_to_entry_of_the_given_board() {
        PlainTaskBoardEntryDto otherBoardEntry = plainEntry("entry-other", "board-2", 7);
        PlainTaskBoardEntryDto boardEntry = plainEntry("entry-1", "board-1", 3);
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskBoardEntries(Set.of(otherBoardEntry, boardEntry));
        Page<TaskDto> taskPage = new PageImpl<>(List.of(taskDto));

        Page<TaskBoardEntryDto> result = converter.convert(taskPage, "board-1");

        TaskBoardEntryDto entryDto = result.getContent().getFirst();
        assertThat(entryDto.getTaskBoardEntryId()).isEqualTo("entry-1");
        assertThat(entryDto.getTaskId()).isEqualTo("task-1");
        assertThat(entryDto.getTaskBoardId()).isEqualTo("board-1");
        assertThat(entryDto.getOrder()).isEqualTo(3);
        assertThat(entryDto.getTask()).isSameAs(taskDto);
    }

    @Test
    void should_map_to_null_when_task_has_no_entry_of_the_given_board() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskBoardEntries(Set.of(plainEntry("entry-other", "board-2", 1)));
        Page<TaskDto> taskPage = new PageImpl<>(List.of(taskDto));

        Page<TaskBoardEntryDto> result = converter.convert(taskPage, "board-1");

        assertThat(result.getContent()).containsExactly((TaskBoardEntryDto) null);
    }

    @Test
    void should_map_to_null_when_task_has_no_entries() {
        TaskDto taskDto = new TaskDto();
        Page<TaskDto> taskPage = new PageImpl<>(List.of(taskDto));

        Page<TaskBoardEntryDto> result = converter.convert(taskPage, "board-1");

        assertThat(result.getContent()).containsExactly((TaskBoardEntryDto) null);
    }

    @Test
    void should_keep_page_metadata() {
        Page<TaskDto> taskPage = new PageImpl<>(List.of(), PageRequest.of(2, 5), 40);

        Page<TaskBoardEntryDto> result = converter.convert(taskPage, "board-1");

        assertThat(result.getTotalElements()).isEqualTo(40);
        assertThat(result.getNumber()).isEqualTo(2);
    }

    private PlainTaskBoardEntryDto plainEntry(String entryId, String boardId, int order) {
        PlainTaskBoardEntryDto plain = new PlainTaskBoardEntryDto();
        plain.setTaskBoardEntryId(entryId);
        plain.setTaskBoardId(boardId);
        plain.setTaskId("task-1");
        plain.setOrder(order);
        return plain;
    }
}

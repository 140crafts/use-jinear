package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class PlainTaskBoardEntryDtoConverterTest extends BaseTest {

    @Mock
    private TaskBoardDtoConverter taskBoardDtoConverter;

    private PlainTaskBoardEntryDtoConverter plainTaskBoardEntryDtoConverter;

    @BeforeEach
    void setUp() {
        plainTaskBoardEntryDtoConverter = Mappers.getMapper(PlainTaskBoardEntryDtoConverter.class);
        ReflectionTestUtils.setField(plainTaskBoardEntryDtoConverter, "taskBoardDtoConverter", taskBoardDtoConverter);
    }

    @Test
    void should_map_plain() {
        Date createdDate = new Date(1000L);
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        TaskBoardEntry entry = new TaskBoardEntry();
        entry.setCreatedDate(createdDate);
        entry.setPassiveId("passive-1");
        entry.setTaskBoardEntryId("entry-1");
        entry.setTaskBoardId("board-1");
        entry.setTaskId("task-1");
        entry.setOrder(2);
        entry.setTaskBoard(taskBoard);
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        PlainTaskBoardEntryDto result = plainTaskBoardEntryDtoConverter.mapPlain(entry);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getTaskBoardEntryId()).isEqualTo("entry-1");
        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOrder()).isEqualTo(2);
        assertThat(result.getTaskBoard()).isSameAs(taskBoardDto);
    }

    @Test
    void should_map_null_to_null() {
        assertThat(plainTaskBoardEntryDtoConverter.mapPlain(null)).isNull();
    }
}

package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class TaskBoardDtoConverterTest extends BaseTest {

    private TaskBoardDtoConverter taskBoardDtoConverter;

    @BeforeEach
    void setUp() {
        taskBoardDtoConverter = Mappers.getMapper(TaskBoardDtoConverter.class);
    }

    @Test
    void should_map() {
        Date createdDate = new Date(1000L);
        Date lastUpdatedDate = new Date(2000L);
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-05-01T10:00:00Z");
        TaskBoard taskBoard = new TaskBoard();
        taskBoard.setCreatedDate(createdDate);
        taskBoard.setLastUpdatedDate(lastUpdatedDate);
        taskBoard.setPassiveId("passive-1");
        taskBoard.setTaskBoardId("board-1");
        taskBoard.setWorkspaceId("workspace-1");
        taskBoard.setProjectId("project-1");
        taskBoard.setOwnerId("owner-1");
        taskBoard.setTitle("Sprint");
        taskBoard.setDueDate(dueDate);
        taskBoard.setState(TaskBoardStateType.CLOSED);
        taskBoard.setColor("1C7ED6");

        TaskBoardDto result = taskBoardDtoConverter.convert(taskBoard);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getLastUpdatedDate()).isEqualTo(lastUpdatedDate);
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getProjectId()).isEqualTo("project-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getTitle()).isEqualTo("Sprint");
        assertThat(result.getDueDate()).isEqualTo(dueDate);
        assertThat(result.getState()).isEqualTo(TaskBoardStateType.CLOSED);
        assertThat(result.getColor()).isEqualTo("1C7ED6");
    }

    @Test
    void should_map_null_to_null() {
        TaskBoardDto result = taskBoardDtoConverter.convert(null);

        assertThat(result).isNull();
    }
}

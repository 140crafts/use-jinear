package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.vo.task.InitializeTaskBoardVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeTaskListVoToEntityConverterTest extends BaseTest {

    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-31T17:00:00Z");

    private InitializeTaskListVoToEntityConverter initializeTaskListVoToEntityConverter;

    @BeforeEach
    void setUp() {
        initializeTaskListVoToEntityConverter = Mappers.getMapper(InitializeTaskListVoToEntityConverter.class);
    }

    @Test
    void should_map_and_open_the_board() {
        InitializeTaskBoardVo initializeTaskBoardVo = new InitializeTaskBoardVo();
        initializeTaskBoardVo.setWorkspaceId("workspace-1");
        initializeTaskBoardVo.setProjectId("project-1");
        initializeTaskBoardVo.setOwnerId("account-owner");
        initializeTaskBoardVo.setTitle("Release board");
        initializeTaskBoardVo.setDueDate(DUE_DATE);
        initializeTaskBoardVo.setColor("1C7ED6");

        TaskBoard taskBoard = initializeTaskListVoToEntityConverter.map(initializeTaskBoardVo);

        assertThat(taskBoard.getTaskBoardId()).isNull();
        assertThat(taskBoard.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(taskBoard.getProjectId()).isEqualTo("project-1");
        assertThat(taskBoard.getOwnerId()).isEqualTo("account-owner");
        assertThat(taskBoard.getTitle()).isEqualTo("Release board");
        assertThat(taskBoard.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(taskBoard.getColor()).isEqualTo("1C7ED6");
        assertThat(taskBoard.getState()).isEqualTo(TaskBoardStateType.OPEN);
    }
}

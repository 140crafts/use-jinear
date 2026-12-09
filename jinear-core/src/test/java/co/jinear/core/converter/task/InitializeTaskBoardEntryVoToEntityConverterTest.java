package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.model.vo.task.InitializeTaskBoardEntryVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeTaskBoardEntryVoToEntityConverterTest extends BaseTest {

    private InitializeTaskBoardEntryVoToEntityConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(InitializeTaskBoardEntryVoToEntityConverter.class);
    }

    @Test
    void should_map_with_order() {
        InitializeTaskBoardEntryVo vo = new InitializeTaskBoardEntryVo();
        vo.setTaskBoardId("board-1");
        vo.setTaskId("task-1");

        TaskBoardEntry result = converter.map(vo, 5);

        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOrder()).isEqualTo(5);
        assertThat(result.getTaskBoardEntryId()).isNull();
        assertThat(result.getPassiveId()).isNull();
    }
}

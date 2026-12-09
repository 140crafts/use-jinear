package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.task.TaskBoardEntryInitializeRequest;
import co.jinear.core.model.vo.task.InitializeTaskBoardEntryVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TaskBoardEntryInitializeRequestConverterTest extends BaseTest {

    private TaskBoardEntryInitializeRequestConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(TaskBoardEntryInitializeRequestConverter.class);
    }

    @Test
    void should_map() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId("board-1");
        request.setTaskId("task-1");

        InitializeTaskBoardEntryVo result = converter.convert(request);

        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
    }

    @Test
    void should_map_null_to_null() {
        InitializeTaskBoardEntryVo convertedNullRequest = converter.convert(null);

        assertThat(convertedNullRequest).isNull();
    }
}

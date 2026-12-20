package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.request.task.TaskBoardUpdateColorRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateDueDateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateStateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateTitleRequest;
import co.jinear.core.model.vo.task.UpdateTaskBoardColorVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardDueDateVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardStateVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardTitleVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TaskBoardUpdateRequestConverterTest extends BaseTest {

    private TaskBoardUpdateRequestConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(TaskBoardUpdateRequestConverter.class);
    }

    @Test
    void should_map_due_date() {
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-05-01T10:00:00Z");
        TaskBoardUpdateDueDateRequest request = new TaskBoardUpdateDueDateRequest();
        request.setTaskBoardId("board-1");
        request.setDueDate(dueDate);

        UpdateTaskBoardDueDateVo result = converter.convert(request, "account-1", "session-1");

        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getDueDate()).isEqualTo(dueDate);
        assertThat(result.getPerformedBy()).isEqualTo("account-1");
        assertThat(result.getPerformedBySessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_title() {
        TaskBoardUpdateTitleRequest request = new TaskBoardUpdateTitleRequest();
        request.setTaskBoardId("board-1");
        request.setTitle("Renamed");

        UpdateTaskBoardTitleVo result = converter.convert(request, "account-1", "session-1");

        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getTitle()).isEqualTo("Renamed");
        assertThat(result.getPerformedBy()).isEqualTo("account-1");
        assertThat(result.getPerformedBySessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_state() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId("board-1");
        request.setState(TaskBoardStateType.CLOSED);

        UpdateTaskBoardStateVo result = converter.convert(request, "account-1", "session-1");

        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getState()).isEqualTo(TaskBoardStateType.CLOSED);
        assertThat(result.getPerformedBy()).isEqualTo("account-1");
        assertThat(result.getPerformedBySessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_color() {
        TaskBoardUpdateColorRequest request = new TaskBoardUpdateColorRequest();
        request.setTaskBoardId("board-1");
        request.setColor("1C7ED6");

        UpdateTaskBoardColorVo result = converter.convert(request, "account-1", "session-1");

        assertThat(result.getTaskBoardId()).isEqualTo("board-1");
        assertThat(result.getColor()).isEqualTo("1C7ED6");
        assertThat(result.getPerformedBy()).isEqualTo("account-1");
        assertThat(result.getPerformedBySessionId()).isEqualTo("session-1");
    }
}

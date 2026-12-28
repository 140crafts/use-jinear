package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.task.TaskBoardInitializeRequest;
import co.jinear.core.model.vo.task.InitializeTaskBoardVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TaskBoardInitializeRequestConverterTest extends BaseTest {

    private TaskBoardInitializeRequestConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(TaskBoardInitializeRequestConverter.class);
    }

    @Test
    void should_map() {
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-05-01T10:00:00Z");
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId("workspace-1");
        request.setProjectId("project-1");
        request.setTitle("Sprint");
        request.setDueDate(dueDate);
        request.setColor("1C7ED6");

        InitializeTaskBoardVo result = converter.convert(request, "owner-1", "session-1");

        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getProjectId()).isEqualTo("project-1");
        assertThat(result.getTitle()).isEqualTo("Sprint");
        assertThat(result.getDueDate()).isEqualTo(dueDate);
        assertThat(result.getColor()).isEqualTo("1C7ED6");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getOwnerSessionId()).isEqualTo("session-1");
    }

    @Test
    void should_map_optional_fields_as_null_when_absent() {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setTitle("Sprint");

        InitializeTaskBoardVo result = converter.convert(request, "owner-1", "session-1");

        assertThat(result.getDueDate()).isNull();
        assertThat(result.getColor()).isNull();
    }
}

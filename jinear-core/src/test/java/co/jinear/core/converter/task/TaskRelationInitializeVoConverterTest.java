package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.request.task.TaskRelationInitializeRequest;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TaskRelationInitializeVoConverterTest extends BaseTest {

    private TaskRelationInitializeVoConverter taskRelationInitializeVoConverter;

    @BeforeEach
    void setUp() {
        taskRelationInitializeVoConverter = Mappers.getMapper(TaskRelationInitializeVoConverter.class);
    }

    @Test
    void should_map() {
        TaskRelationInitializeRequest taskRelationInitializeRequest = new TaskRelationInitializeRequest();
        taskRelationInitializeRequest.setTaskId("task-1");
        taskRelationInitializeRequest.setRelatedTaskId("task-2");
        taskRelationInitializeRequest.setRelation(TaskRelationType.SUBTASK);
        TaskDto taskDto = new TaskDto();
        taskDto.setWorkspaceId("workspace-1");
        taskDto.setProjectId("project-1");

        TaskRelationInitializeVo taskRelationInitializeVo = taskRelationInitializeVoConverter.map(taskRelationInitializeRequest, "account-owner", "session-1", taskDto);

        assertThat(taskRelationInitializeVo.getTaskId()).isEqualTo("task-1");
        assertThat(taskRelationInitializeVo.getRelatedTaskId()).isEqualTo("task-2");
        assertThat(taskRelationInitializeVo.getRelation()).isEqualTo(TaskRelationType.SUBTASK);
        assertThat(taskRelationInitializeVo.getPerformedBy()).isEqualTo("account-owner");
        assertThat(taskRelationInitializeVo.getPerformedBySessionId()).isEqualTo("session-1");
        assertThat(taskRelationInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(taskRelationInitializeVo.getProjectId()).isEqualTo("project-1");
    }
}

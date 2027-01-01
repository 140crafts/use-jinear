package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueVoConverter;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.vo.task.TaskDuplicateVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskDuplicateVoConverterTest extends BaseTest {

    private final TaskDuplicateVoConverter taskDuplicateVoConverter = new TaskDuplicateVoConverter(new TaskCustomFieldValueVoConverter());

    @Test
    void should_make_performing_account_the_owner_and_leave_out_missing_content() {
        TaskDto sourceTask = new TaskDto();
        sourceTask.setOwnerId("first-owner");
        sourceTask.setTitle("Write release notes");
        sourceTask.setTopicId("deleted-topic");
        sourceTask.setTaskId("source-task");

        TaskInitializeVo result = taskDuplicateVoConverter.map(buildTaskDuplicateVo(sourceTask, Set.of()));

        assertThat(result.getOwnerId()).isEqualTo("performer");
        assertThat(result.getOwnerSessionId()).isEqualTo("session");
        assertThat(result.getTitle()).isEqualTo("Write release notes");
        assertThat(result.getDuplicatedFromTaskId()).isEqualTo("source-task");
        assertThat(result.getTopicId()).isNull();
        assertThat(result.getDescription()).isNull();
        assertThat(result.getAssignedTo()).isNull();
        assertThat(result.getCollaboratorIds()).isEmpty();
        assertThat(result.getChecklists()).isEmpty();
        assertThat(result.getCustomFieldValues()).isEmpty();
        assertThat(result.getBoardId()).isNull();
    }

    @Test
    void should_leave_out_assignee_and_collaborators_without_project_access() {
        TaskCollaboratorDto collaborator = new TaskCollaboratorDto();
        collaborator.setAccountId("member");
        TaskCollaboratorDto collaboratorThatLeft = new TaskCollaboratorDto();
        collaboratorThatLeft.setAccountId("left");
        TaskDto sourceTask = new TaskDto();
        sourceTask.setAssignedTo("left");
        sourceTask.setTaskCollaborators(Set.of(collaborator, collaboratorThatLeft));

        TaskInitializeVo result = taskDuplicateVoConverter.map(buildTaskDuplicateVo(sourceTask, Set.of("member")));

        assertThat(result.getAssignedTo()).isNull();
        assertThat(result.getCollaboratorIds()).containsExactly("member");
    }

    private TaskDuplicateVo buildTaskDuplicateVo(TaskDto sourceTask, Set<String> accountIdsWithProjectAccess) {
        TaskDuplicateVo taskDuplicateVo = new TaskDuplicateVo();
        taskDuplicateVo.setSourceTask(sourceTask);
        taskDuplicateVo.setPerformedBy("performer");
        taskDuplicateVo.setPerformedBySessionId("session");
        taskDuplicateVo.setAccountIdsWithProjectAccess(accountIdsWithProjectAccess);
        taskDuplicateVo.setActiveCustomFields(List.of());
        return taskDuplicateVo;
    }
}

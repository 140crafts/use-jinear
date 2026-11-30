package co.jinear.core.task;

import co.jinear.core.converter.task.TaskDtoConverter;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.repository.TaskRepository;
import co.jinear.core.service.richtext.RichTextInitializeService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.TaskLockService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskUpdateService;
import co.jinear.core.service.task.reminder.TaskReminderDateUpdateService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.task.subscription.TaskSubscriptionOperationService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicSequenceService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;

class TaskWorkflowStatusResponseTest {

    private final TaskRepository taskRepository = Mockito.mock(TaskRepository.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TeamWorkflowStatusRetrieveService workflowStatusRetrieveService = Mockito.mock(TeamWorkflowStatusRetrieveService.class);
    private final TaskDtoConverter taskDtoConverter = Mockito.mock(TaskDtoConverter.class);

    private TeamWorkflowStatusDto status(String name, TeamWorkflowStateGroup group) {
        TeamWorkflowStatusDto status = new TeamWorkflowStatusDto();
        status.setName(name);
        status.setWorkflowStateGroup(group);
        return status;
    }

    private TaskUpdateService taskUpdateService() {
        return new TaskUpdateService(
                taskRetrieveService,
                taskRepository,
                workflowStatusRetrieveService,
                Mockito.mock(RichTextInitializeService.class),
                Mockito.mock(TaskLockService.class),
                Mockito.mock(TopicSequenceService.class),
                Mockito.mock(TaskSubscriptionConverter.class),
                Mockito.mock(TaskSubscriptionOperationService.class),
                Mockito.mock(TaskReminderDateUpdateService.class),
                Mockito.mock(TaskReminderOperationService.class),
                Mockito.mock(TaskFtsRefreshService.class),
                taskDtoConverter);
    }

    @Test
    void aStatusChangeAnswersWithTheNewStatusNotTheOneLoadedBeforeIt() {
        TeamWorkflowStatusDto started = status("Started", TeamWorkflowStateGroup.STARTED);
        Task task = new Task();
        Mockito.when(workflowStatusRetrieveService.retrieve("status-started")).thenReturn(started);
        Mockito.when(taskRetrieveService.retrieveEntity("task-1")).thenReturn(task);
        Mockito.when(taskRepository.save(task)).thenReturn(task);
        Mockito.when(taskDtoConverter.map(task)).thenReturn(new TaskDto());
        Mockito.when(taskDtoConverter.map(ArgumentMatchers.any(TaskDto.class), ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    UpdateTaskWorkflowDto updated = new UpdateTaskWorkflowDto();
                    updated.setTaskDto(invocation.getArgument(0));
                    return updated;
                });

        UpdateTaskWorkflowDto updated = taskUpdateService().updateTaskWorkflow("task-1", "status-started");

        assertThat(updated.getTaskDto().getWorkflowStatus()).isSameAs(started);
    }
}

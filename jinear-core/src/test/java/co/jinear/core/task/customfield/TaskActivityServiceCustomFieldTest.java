package co.jinear.core.task.customfield;

import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.taskreachout.TaskReachOutService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;

class TaskActivityServiceCustomFieldTest {

    private final WorkspaceActivityService workspaceActivityService = Mockito.mock(WorkspaceActivityService.class);
    private final TaskReachOutService taskReachOutService = Mockito.mock(TaskReachOutService.class);
    private final TaskActivityService taskActivityService = new TaskActivityService(workspaceActivityService, taskReachOutService);

    @Test
    void aCustomFieldChangeWritesBothStatesAndGivesTheFieldNameToTheSubscriberNotification() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId("ws-1");
        task.setTeamId("team-1");
        String oldState = "{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[]}";
        String newState = "{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[{\"optionIdOrAccountId\":\"size-m\",\"label\":\"M\"}]}";

        taskActivityService.initializeCustomFieldUpdateActivity("caller", "session-1", task, "field-1", "Size", oldState, newState);

        ArgumentCaptor<WorkspaceActivityCreateVo> activity = ArgumentCaptor.forClass(WorkspaceActivityCreateVo.class);
        Mockito.verify(workspaceActivityService).createWorkspaceActivity(activity.capture());
        assertThat(activity.getValue().getType()).isEqualTo(WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        assertThat(activity.getValue().getRelatedObjectId()).isEqualTo("field-1");
        assertThat(activity.getValue().getOldState()).isEqualTo(oldState);
        assertThat(activity.getValue().getNewState()).isEqualTo(newState);
        ArgumentCaptor<NotifyTaskSubscribersVo> notification = ArgumentCaptor.forClass(NotifyTaskSubscribersVo.class);
        Mockito.verify(taskReachOutService).notifyTaskSubscribers(notification.capture());
        assertThat(notification.getValue().getWorkspaceActivityType()).isEqualTo(WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        assertThat(notification.getValue().getPerformingAccountSessionId()).isEqualTo("session-1");
        assertThat(notification.getValue().getCustomFieldName()).isEqualTo("Size");
    }
}

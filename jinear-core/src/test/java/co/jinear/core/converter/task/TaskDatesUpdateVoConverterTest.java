package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskDateUpdateRequest;
import co.jinear.core.model.vo.task.TaskAssigneeUpdateVo;
import co.jinear.core.model.vo.task.TaskDatesUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TaskDatesUpdateVoConverterTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2026-12-08T09:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-10T17:00:00Z");

    private TaskDatesUpdateVoConverter taskDatesUpdateVoConverter;

    @BeforeEach
    void setUp() {
        taskDatesUpdateVoConverter = Mappers.getMapper(TaskDatesUpdateVoConverter.class);
    }

    @Test
    void should_map_date_update_request() {
        TaskDateUpdateRequest taskDateUpdateRequest = new TaskDateUpdateRequest();
        taskDateUpdateRequest.setAssignedDate(ASSIGNED_DATE);
        taskDateUpdateRequest.setDueDate(DUE_DATE);
        taskDateUpdateRequest.setHasPreciseAssignedDate(true);
        taskDateUpdateRequest.setHasPreciseDueDate(false);

        TaskDatesUpdateVo taskDatesUpdateVo = taskDatesUpdateVoConverter.map(taskDateUpdateRequest, TASK_ID);

        assertThat(taskDatesUpdateVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskDatesUpdateVo.getAssignedDate()).isEqualTo(ASSIGNED_DATE);
        assertThat(taskDatesUpdateVo.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(taskDatesUpdateVo.getHasPreciseAssignedDate()).isTrue();
        assertThat(taskDatesUpdateVo.getHasPreciseDueDate()).isFalse();
    }

    @Test
    void should_map_assignee_update_request() {
        TaskAssigneeUpdateRequest taskAssigneeUpdateRequest = new TaskAssigneeUpdateRequest();
        taskAssigneeUpdateRequest.setAssigneeId("account-member");

        TaskAssigneeUpdateVo taskAssigneeUpdateVo = taskDatesUpdateVoConverter.map(taskAssigneeUpdateRequest, TASK_ID);

        assertThat(taskAssigneeUpdateVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskAssigneeUpdateVo.getAssigneeId()).isEqualTo("account-member");
    }
}

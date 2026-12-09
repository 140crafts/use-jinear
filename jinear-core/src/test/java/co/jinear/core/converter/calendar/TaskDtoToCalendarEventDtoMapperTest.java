package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.calendar.CalendarEventSourceType;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TaskDtoToCalendarEventDtoMapperTest extends BaseTest {

    private final TaskDtoToCalendarEventDtoMapper mapper = new TaskDtoToCalendarEventDtoMapper();

    @Test
    void should_map_task_as_calendar_event_of_task_source() {
        ZonedDateTime assignedDate = ZonedDateTime.parse("2026-03-01T10:00:00Z");
        ZonedDateTime dueDate = ZonedDateTime.parse("2026-03-02T10:00:00Z");
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setWorkspaceId("workspace-1");
        taskDto.setTitle("Release planning");
        RichTextDto description = new RichTextDto();
        description.setValue("Plan the release");
        taskDto.setDescription(description);
        taskDto.setAssignedDate(assignedDate);
        taskDto.setDueDate(dueDate);
        taskDto.setHasPreciseAssignedDate(Boolean.TRUE);
        taskDto.setHasPreciseDueDate(Boolean.FALSE);

        CalendarEventDto result = mapper.map(taskDto);

        assertThat(result.getCalendarEventId()).isEqualTo("task-1");
        assertThat(result.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(result.getTitle()).isEqualTo("Release planning");
        assertThat(result.getDescription()).isSameAs(description);
        assertThat(result.getAssignedDate()).isEqualTo(assignedDate);
        assertThat(result.getDueDate()).isEqualTo(dueDate);
        assertThat(result.getHasPreciseAssignedDate()).isTrue();
        assertThat(result.getHasPreciseDueDate()).isFalse();
        assertThat(result.getCalendarEventSourceType()).isEqualTo(CalendarEventSourceType.TASK);
        assertThat(result.getRelatedTask()).isSameAs(taskDto);
    }
}

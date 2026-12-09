package co.jinear.core.converter.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.entity.reminder.Reminder;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.request.task.TaskInitializeReminderRequest;
import co.jinear.core.model.vo.reminder.ReminderInitializeVo;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderConverterTest extends BaseTest {

    private static final ZonedDateTime DATE = ZonedDateTime.parse("2027-03-01T09:00:00Z");
    private static final ZonedDateTime END = ZonedDateTime.parse("2027-04-01T09:00:00Z");

    private final ReminderConverter reminderConverter = Mappers.getMapper(ReminderConverter.class);

    @Test
    void should_map_initialize_vo_to_entity() {
        ReminderInitializeVo vo = new ReminderInitializeVo();
        vo.setOwnerId("owner-1");
        vo.setRelatedObjectId("task-1");
        vo.setType(ReminderType.TASK);
        vo.setRepeatType(RepeatType.WEEKLY);
        vo.setRepeatStart(DATE);
        vo.setRepeatEnd(END);

        Reminder result = reminderConverter.map(vo);

        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getRelatedObjectId()).isEqualTo("task-1");
        assertThat(result.getType()).isEqualTo(ReminderType.TASK);
        assertThat(result.getRepeatType()).isEqualTo(RepeatType.WEEKLY);
        assertThat(result.getRepeatStart()).isEqualTo(DATE);
        assertThat(result.getRepeatEnd()).isEqualTo(END);
        assertThat(result.getReminderId()).isNull();
    }

    @Test
    void should_map_entity_to_dto() {
        Reminder reminder = new Reminder();
        reminder.setReminderId("reminder-1");
        reminder.setOwnerId("owner-1");
        reminder.setRelatedObjectId("task-1");
        reminder.setType(ReminderType.TASK);
        reminder.setRepeatType(RepeatType.DAILY);
        reminder.setRepeatStart(DATE);
        reminder.setRepeatEnd(END);

        ReminderDto result = reminderConverter.map(reminder);

        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getRelatedObjectId()).isEqualTo("task-1");
        assertThat(result.getType()).isEqualTo(ReminderType.TASK);
        assertThat(result.getRepeatType()).isEqualTo(RepeatType.DAILY);
        assertThat(result.getRepeatStart()).isEqualTo(DATE);
        assertThat(result.getRepeatEnd()).isEqualTo(END);
    }

    @Test
    void should_map_task_initialize_request_with_task_and_owner_id() {
        TaskInitializeReminderRequest request = new TaskInitializeReminderRequest();
        request.setBeforeAssignedDate(true);
        request.setBeforeDueDate(false);
        request.setSpecificRemindDate(DATE);
        request.setSpecificRemindRepeatEnd(END);
        request.setSpecificRemindDateRepeatType(RepeatType.MONTHLY);

        InitializeTaskRemindersVo result = reminderConverter.map(request, "task-1", "owner-1");

        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getBeforeAssignedDate()).isTrue();
        assertThat(result.getBeforeDueDate()).isFalse();
        assertThat(result.getSpecificRemindDate()).isEqualTo(DATE);
        assertThat(result.getSpecificRemindRepeatEnd()).isEqualTo(END);
        assertThat(result.getSpecificRemindDateRepeatType()).isEqualTo(RepeatType.MONTHLY);
    }
}

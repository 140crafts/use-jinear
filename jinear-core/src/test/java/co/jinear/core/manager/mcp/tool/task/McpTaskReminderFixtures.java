package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskReminderScheduleDto;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.response.reminder.ReminderResponse;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

final class McpTaskReminderFixtures {

    static final String TASK_ID = "task-1";
    static final ZonedDateTime START_DATE = ZonedDateTime.parse("2099-01-05T09:00:00Z");
    static final ZonedDateTime WEEKLY_NEXT = ZonedDateTime.parse("2099-01-12T09:00:00+03:00");
    static final ZonedDateTime WEEKLY_END = ZonedDateTime.parse("2099-03-01T09:00:00Z");

    private McpTaskReminderFixtures() {
    }

    static TaskReminderDto taskReminder(String taskReminderId, String reminderId, TaskReminderType type,
                                        RepeatType repeatType, ZonedDateTime repeatEnd) {
        ReminderDto reminder = new ReminderDto();
        reminder.setReminderId(reminderId);
        reminder.setOwnerId("account-1");
        reminder.setRelatedObjectId(TASK_ID);
        reminder.setRepeatType(repeatType);
        reminder.setRepeatEnd(repeatEnd);
        TaskReminderDto taskReminder = new TaskReminderDto();
        taskReminder.setTaskReminderId(taskReminderId);
        taskReminder.setTaskId(TASK_ID);
        taskReminder.setReminderId(reminderId);
        taskReminder.setTaskReminderType(type);
        taskReminder.setReminder(reminder);
        return taskReminder;
    }

    static TaskReminderScheduleDto schedule(TaskReminderDto taskReminder, ZonedDateTime nextRemindDate) {
        TaskReminderScheduleDto schedule = new TaskReminderScheduleDto();
        schedule.setTaskReminder(taskReminder);
        schedule.setNextRemindDate(nextRemindDate);
        return schedule;
    }

    static List<TaskReminderScheduleDto> schedules() {
        TaskReminderDto start = taskReminder("tr-start", "r-start", TaskReminderType.ASSIGNED_DATE, RepeatType.NONE, null);
        TaskReminderDto weekly = taskReminder("tr-weekly", "r-weekly", TaskReminderType.SPECIFIC_DATE, RepeatType.WEEKLY, WEEKLY_END);
        TaskReminderDto due = taskReminder("tr-due", "r-due", TaskReminderType.DUE_DATE, RepeatType.NONE, null);
        TaskReminderScheduleDto startSchedule = schedule(start, START_DATE);
        TaskReminderScheduleDto weeklySchedule = schedule(weekly, WEEKLY_NEXT);
        TaskReminderScheduleDto dueSchedule = schedule(due, null);
        return List.of(startSchedule, weeklySchedule, dueSchedule);
    }

    static ReminderResponse created(String... reminderIds) {
        List<ReminderDto> reminders = new ArrayList<>();
        for (String reminderId : reminderIds) {
            ReminderDto reminder = new ReminderDto();
            reminder.setReminderId(reminderId);
            reminders.add(reminder);
        }
        ReminderResponse response = new ReminderResponse();
        response.setReminders(reminders);
        return response;
    }
}

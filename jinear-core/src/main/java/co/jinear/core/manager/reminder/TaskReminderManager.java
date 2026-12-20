package co.jinear.core.manager.reminder;

import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskReminderScheduleDto;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.request.reminder.TaskReminderInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.reminder.ReminderJobResponse;
import co.jinear.core.model.response.reminder.ReminderResponse;
import co.jinear.core.model.vo.task.InitializeTaskRemindersVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.reminder.job.ReminderJobRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.task.reminder.TaskReminderRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskReminderManager {

    private final ReminderConverter reminderConverter;
    private final SessionInfoService sessionInfoService;
    private final TaskAccessValidator taskAccessValidator;
    private final TaskReminderOperationService taskReminderOperationService;
    private final TaskReminderRetrieveService taskReminderRetrieveService;
    private final ReminderJobRetrieveService reminderJobRetrieveService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskActivityService taskActivityService;

    public ReminderResponse initializeTaskReminder(TaskReminderInitializeRequest reminderInitializeRequest) {
        final String taskId = reminderInitializeRequest.getTaskId();
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        log.info("Initialize task reminder has started. currentAccountId: {}, taskId: {}", currentAccountId, taskId);
        InitializeTaskRemindersVo initializeTaskRemindersVo = reminderConverter.map(reminderInitializeRequest, taskId, currentAccountId);
        List<ReminderDto> reminders = taskReminderOperationService.initializeTaskReminders(initializeTaskRemindersVo);
        taskActivityService.initializeTaskRemindersInitializedActivities(currentAccountId, currentAccountSessionId, taskDto, reminders);
        return mapResponse(reminders);
    }

    public BaseResponse passivizeTaskReminder(String taskReminderId) {
        final String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskReminderDto taskReminderDto = taskReminderRetrieveService.retrieve(taskReminderId);
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskReminderDto.getTaskId());
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        log.info("Passivize task reminder has started. currentAccountId: {}", currentAccountId);
        taskReminderOperationService.passivizeTaskReminder(taskReminderId);
        taskActivityService.initializeTaskReminderRemovedActivity(currentAccountId, currentAccountSessionId, taskDto, taskReminderDto);
        return new BaseResponse();
    }

    public ReminderJobResponse retrieveNextJob(String taskReminderId) {
        final String currentAccountId = sessionInfoService.currentAccountId();
        TaskReminderDto taskReminderDto = taskReminderRetrieveService.retrieve(taskReminderId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskReminderDto.getTaskId());
        log.info("Retrieve next reminder job has started. currentAccountId: {}, taskReminderId: {}", currentAccountId, taskReminderId);
        ReminderJobDto reminderJobDto = taskReminderRetrieveService.retrieveNextPendingReminderJob(taskReminderId);
        return mapResponse(reminderJobDto);
    }

    public List<TaskReminderScheduleDto> retrieveTaskReminderSchedules(String taskId) {
        final String currentAccountId = sessionInfoService.currentAccountId();
        taskAccessValidator.validateTaskAccess(currentAccountId, taskId);
        log.info("Retrieve task reminder schedules has started. currentAccountId: {}, taskId: {}", currentAccountId, taskId);
        List<TaskReminderDto> taskReminders = taskReminderRetrieveService.retrieveAllWithRelatedTask(taskId);
        List<String> reminderIds = taskReminders.stream()
                .map(TaskReminderDto::getReminderId)
                .toList();
        Map<String, ZonedDateTime> nextRemindDates = reminderJobRetrieveService.retrieveEarliestDates(reminderIds, ReminderJobStatus.PENDING);
        return taskReminders.stream()
                .map(taskReminderDto -> mapSchedule(taskReminderDto, nextRemindDates))
                .toList();
    }

    private TaskReminderScheduleDto mapSchedule(TaskReminderDto taskReminderDto, Map<String, ZonedDateTime> nextRemindDates) {
        TaskReminderScheduleDto schedule = new TaskReminderScheduleDto();
        schedule.setTaskReminder(taskReminderDto);
        schedule.setNextRemindDate(nextRemindDates.get(taskReminderDto.getReminderId()));
        return schedule;
    }

    private ReminderResponse mapResponse(List<ReminderDto> reminders) {
        ReminderResponse response = new ReminderResponse();
        response.setReminders(reminders);
        return response;
    }

    private ReminderJobResponse mapResponse(ReminderJobDto reminderJobDto) {
        ReminderJobResponse response = new ReminderJobResponse();
        response.setReminderJobDto(reminderJobDto);
        return response;
    }
}

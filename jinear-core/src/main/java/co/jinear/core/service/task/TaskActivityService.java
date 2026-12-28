package co.jinear.core.service.task;

import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.task.taskreachout.TaskReachOutService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import co.jinear.core.system.util.ZonedDateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskActivityService {

    private static final String COMMA = ",";

    private final WorkspaceActivityService workspaceActivityService;
    private final TaskReachOutService taskReachOutService;

    public void initializeNewTaskActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_INITIALIZED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto);
        vo.setNewState(taskDto.getTitle());
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(taskDto, type, performingAccountSessionId);
    }

    public void initializeEditTitleActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = WorkspaceActivityType.EDIT_TASK_TITLE;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        vo.setOldState(before.getTitle());
        vo.setNewState(after.getTitle());
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeEditDescriptionActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = WorkspaceActivityType.EDIT_TASK_DESC;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        Optional.of(before).map(TaskDto::getDescription).map(RichTextDto::getRichTextId).ifPresent(vo::setOldState);
        Optional.of(after).map(TaskDto::getDescription).map(RichTextDto::getRichTextId).ifPresent(vo::setNewState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeStatusUpdateActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = initializeStatusUpdateActivityWithoutNotification(performedBy, performingAccountSessionId, before, after);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public WorkspaceActivityType initializeStatusUpdateActivityWithoutNotification(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        Optional.of(before).map(TaskDto::getWorkflowStatusId).ifPresent(vo::setOldState);
        Optional.of(after).map(TaskDto::getWorkflowStatusId).ifPresent(vo::setNewState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        return type;
    }

    public void initializeTopicUpdateActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = initializeTopicUpdateActivityWithoutNotification(performedBy, performingAccountSessionId, before, after);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public WorkspaceActivityType initializeTopicUpdateActivityWithoutNotification(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_UPDATE_TOPIC;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        Optional.of(before).map(TaskDto::getTopicId).ifPresent(vo::setOldState);
        Optional.of(after).map(TaskDto::getTopicId).ifPresent(vo::setNewState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        return type;
    }

    public void initializeDatesUpdateActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after, String performerTimeZone) {
        initializeAssignedDateUpdateActivityIfChanged(performedBy, performingAccountSessionId, before, after, performerTimeZone)
                .ifPresent(type -> notifyTaskSubscribers(after, type, performingAccountSessionId));
        initializeDueDateUpdateActivityIfChanged(performedBy, performingAccountSessionId, before, after, performerTimeZone)
                .ifPresent(type -> notifyTaskSubscribers(after, type, performingAccountSessionId));
    }

    public List<WorkspaceActivityType> initializeDatesUpdateActivitiesWithoutNotification(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after, String performerTimeZone) {
        Optional<WorkspaceActivityType> assignedDateActivityType = initializeAssignedDateUpdateActivityIfChanged(performedBy, performingAccountSessionId, before, after, performerTimeZone);
        Optional<WorkspaceActivityType> dueDateActivityType = initializeDueDateUpdateActivityIfChanged(performedBy, performingAccountSessionId, before, after, performerTimeZone);
        return Stream.of(assignedDateActivityType, dueDateActivityType)
                .flatMap(Optional::stream)
                .toList();
    }

    public void initializeAssigneeUpdateActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = initializeAssigneeUpdateActivityWithoutNotification(performedBy, performingAccountSessionId, before, after);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public WorkspaceActivityType initializeAssigneeUpdateActivityWithoutNotification(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_CHANGE_ASSIGNEE;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        Optional.of(before).map(TaskDto::getAssignedTo).ifPresent(vo::setOldState);
        Optional.of(after).map(TaskDto::getAssignedTo).ifPresent(vo::setNewState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        return type;
    }

    public void initializeCollaboratorUpdateActivity(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        List<String> taskCollaboratorsBefore = Optional.of(before)
                .map(TaskDto::getTaskCollaborators)
                .orElseGet(Collections::emptySet)
                .stream()
                .map(TaskCollaboratorDto::getAccountId)
                .toList();
        List<String> taskCollaboratorsAfter = Optional.of(after)
                .map(TaskDto::getTaskCollaborators)
                .orElseGet(Collections::emptySet)
                .stream()
                .map(TaskCollaboratorDto::getAccountId)
                .toList();

        String joinedCollaboratorsBefore = StringUtils.join(taskCollaboratorsBefore, COMMA);
        String joinedCollaboratorsAfter = StringUtils.join(taskCollaboratorsAfter, COMMA);
        vo.setOldState(joinedCollaboratorsBefore);
        vo.setNewState(joinedCollaboratorsAfter);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistCreateActivity(String performedBy, String performingAccountSessionId, TaskDto after, ChecklistDto checklistDto) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_INITIALIZED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, checklistDto.getChecklistId());
        vo.setNewState(checklistDto.getChecklistId());
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistRemovedActivity(String performedBy, String performingAccountSessionId, TaskDto after, ChecklistDto checklistDto) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_REMOVED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, checklistDto.getChecklistId());
        vo.setOldState(checklistDto.getChecklistId());
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistTitleChangedActivity(String performedBy, String performingAccountSessionId, TaskDto after, ChecklistDto oldChecklist, ChecklistDto newChecklist) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_TITLE_CHANGED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, newChecklist.getChecklistId());
        vo.setOldState(oldChecklist.getTitle());
        vo.setNewState(newChecklist.getTitle());
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistItemCheckedStatusChangedActivity(String performedBy, String performingAccountSessionId, TaskDto after, String checklistItemId, Boolean oldCheckedStatus, Boolean newCheckedStatus) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, checklistItemId);
        Optional.ofNullable(oldCheckedStatus).map(String::valueOf).ifPresent(vo::setOldState);
        Optional.ofNullable(newCheckedStatus).map(String::valueOf).ifPresent(vo::setNewState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistItemLabelChangedActivity(String performedBy, String performingAccountSessionId, TaskDto after, String checklistItemId, String oldLabel, String newLabel) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_ITEM_LABEL_CHANGED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, checklistItemId);
        Optional.ofNullable(oldLabel).ifPresent(vo::setOldState);
        Optional.ofNullable(newLabel).ifPresent(vo::setNewState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistItemRemovedActivity(String performedBy, String performingAccountSessionId, TaskDto after, String checklistItemId) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_ITEM_REMOVED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, checklistItemId);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeChecklistItemInitializedActivity(String performedBy, String performingAccountSessionId, TaskDto after, String checklistItemId) {
        WorkspaceActivityType type = WorkspaceActivityType.CHECKLIST_ITEM_INITIALIZED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, checklistItemId);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(after, type, performingAccountSessionId);
    }

    public void initializeTaskAddedToTaskBoardActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, String taskBoardId) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_BOARD_ENTRY_INIT;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto, taskBoardId);
        vo.setType(type);
        vo.setBoardId(taskBoardId);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(taskDto, type, performingAccountSessionId);
    }

    public void initializeTaskRemovedFromTaskBoardActivity(String performedBy, String performingAccountSessionId, TaskBoardEntryDto boardEntryDto) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_BOARD_ENTRY_REMOVED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, boardEntryDto.getTask(), boardEntryDto.getTaskBoardId());
        vo.setType(type);
        vo.setBoardId(boardEntryDto.getTaskBoardId());
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(boardEntryDto.getTask(), type, performingAccountSessionId);
    }

    public void initializeTaskOrderChangedOnTaskBoardActivity(String performedBy, String performingAccountSessionId, TaskBoardEntryDto boardEntryDto) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_BOARD_ENTRY_ORDER_CHANGE;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, boardEntryDto.getTask(), boardEntryDto.getTaskBoardId());
        vo.setType(type);
        vo.setBoardId(boardEntryDto.getTaskBoardId());
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(boardEntryDto.getTask(), type, performingAccountSessionId);
    }

    public void initializeTaskAttachmentAddedActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, String mediaId) {
        WorkspaceActivityType type = WorkspaceActivityType.ATTACHMENT_ADDED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto, mediaId);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(taskDto, type, performingAccountSessionId);
    }

    public void initializeTaskAttachmentDeletedActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, AccessibleMediaDto accessibleMediaDto) {
        WorkspaceActivityType type = WorkspaceActivityType.ATTACHMENT_DELETED;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto, accessibleMediaDto.getMediaId());
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(taskDto, type, performingAccountSessionId);
    }

    public void initializeNewCommentActivity(String performedBy, String performingAccountSessionId, String commentId, TaskDto before) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_NEW_COMMENT;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, before);
        vo.setNewState(commentId);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribers(before, type, performingAccountSessionId);
    }

    public void initializeCustomFieldUpdateActivity(String performedBy, String performingAccountSessionId, TaskDto after, String taskCustomFieldId,
                                                    String customFieldName, String oldState, String newState) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after, taskCustomFieldId);
        vo.setOldState(oldState);
        vo.setNewState(newState);
        vo.setType(type);
        workspaceActivityService.createWorkspaceActivity(vo);
        notifyTaskSubscribersOfCustomFieldChange(after, customFieldName, performingAccountSessionId);
    }

    public void initializeTaskCommentDeletedActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, String commentId) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto);
        vo.setOldState(commentId);
        vo.setType(WorkspaceActivityType.TASK_COMMENT_DELETED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskAttachmentVisibilityChangedActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, MediaDto mediaDtoBeforeChange, MediaVisibilityType newMediaVisibilityType) {
        if (Objects.equals(mediaDtoBeforeChange.getVisibility(), newMediaVisibilityType)) {
            return;
        }
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto, mediaDtoBeforeChange.getMediaId());
        Optional.of(mediaDtoBeforeChange).map(MediaDto::getVisibility).map(MediaVisibilityType::name).ifPresent(vo::setOldState);
        Optional.ofNullable(newMediaVisibilityType).map(MediaVisibilityType::name).ifPresent(vo::setNewState);
        vo.setType(WorkspaceActivityType.ATTACHMENT_VISIBILITY_CHANGED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskRemindersInitializedActivities(String performedBy, String performingAccountSessionId, TaskDto taskDto, List<ReminderDto> reminderDtos) {
        reminderDtos.forEach(reminderDto -> initializeTaskReminderInitializedActivity(performedBy, performingAccountSessionId, taskDto, reminderDto));
    }

    public void initializeTaskReminderRemovedActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, TaskReminderDto taskReminderDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto, taskReminderDto.getReminderId());
        vo.setType(WorkspaceActivityType.TASK_REMINDER_REMOVED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeTaskReminderInitializedActivity(String performedBy, String performingAccountSessionId, TaskDto taskDto, ReminderDto reminderDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, taskDto, reminderDto.getReminderId());
        vo.setType(WorkspaceActivityType.TASK_REMINDER_INITIALIZED);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private Optional<WorkspaceActivityType> initializeAssignedDateUpdateActivityIfChanged(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after, String performerTimeZone) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        Optional.of(before)
                .map(TaskDto::getAssignedDate)
                .map(assignedDate -> formatAsPreciseTimeOrDayInTimeZone(assignedDate, before.getHasPreciseAssignedDate(), performerTimeZone))
                .ifPresent(vo::setOldState);
        Optional.of(after)
                .map(TaskDto::getAssignedDate)
                .map(assignedDate -> formatAsPreciseTimeOrDayInTimeZone(assignedDate, after.getHasPreciseAssignedDate(), performerTimeZone))
                .ifPresent(vo::setNewState);
        vo.setType(type);
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return Optional.empty();
        }
        workspaceActivityService.createWorkspaceActivity(vo);
        return Optional.of(type);
    }

    private Optional<WorkspaceActivityType> initializeDueDateUpdateActivityIfChanged(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after, String performerTimeZone) {
        WorkspaceActivityType type = WorkspaceActivityType.TASK_CHANGE_DUE_DATE;
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performingAccountSessionId, after);
        Optional.of(before)
                .map(TaskDto::getDueDate)
                .map(dueDate -> formatAsPreciseTimeOrDayInTimeZone(dueDate, before.getHasPreciseDueDate(), performerTimeZone))
                .ifPresent(vo::setOldState);
        Optional.of(after)
                .map(TaskDto::getDueDate)
                .map(dueDate -> formatAsPreciseTimeOrDayInTimeZone(dueDate, after.getHasPreciseDueDate(), performerTimeZone))
                .ifPresent(vo::setNewState);
        vo.setType(type);
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return Optional.empty();
        }
        workspaceActivityService.createWorkspaceActivity(vo);
        return Optional.of(type);
    }

    private String formatAsPreciseTimeOrDayInTimeZone(ZonedDateTime date, Boolean hasPreciseTime, String timeZone) {
        if (Boolean.TRUE.equals(hasPreciseTime)) {
            return ZonedDateHelper.formatWithDateTimeFormat5(date);
        }
        ZonedDateTime dateInTimeZone = ZonedDateHelper.atTimeZone(date, timeZone);
        return ZonedDateHelper.formatWithDateTimeFormat4(dateInTimeZone);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performingAccountSessionId, TaskDto taskDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskDto.getWorkspaceId())
                .projectId(taskDto.getProjectId())
                .taskId(taskDto.getTaskId())
                .performedBy(performedBy)
                .performedBySessionId(performingAccountSessionId)
                .relatedObjectId(taskDto.getTaskId())
                .build();
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performingAccountSessionId, TaskDto taskDto, String relatedObjectId) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskDto.getWorkspaceId())
                .projectId(taskDto.getProjectId())
                .taskId(taskDto.getTaskId())
                .performedBy(performedBy)
                .performedBySessionId(performingAccountSessionId)
                .relatedObjectId(relatedObjectId)
                .build();
    }

    private void notifyTaskSubscribersOfCustomFieldChange(TaskDto taskDto, String customFieldName, String performingAccountSessionId) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(taskDto);
        notifyTaskSubscribersVo.setWorkspaceActivityType(WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        notifyTaskSubscribersVo.setPerformingAccountSessionId(performingAccountSessionId);
        notifyTaskSubscribersVo.setCustomFieldName(customFieldName);
        taskReachOutService.notifyTaskSubscribers(notifyTaskSubscribersVo);
    }

    private void notifyTaskSubscribers(TaskDto taskDto, WorkspaceActivityType type, String performingAccountSessionId) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = new NotifyTaskSubscribersVo();
        notifyTaskSubscribersVo.setTaskDto(taskDto);
        notifyTaskSubscribersVo.setWorkspaceActivityType(type);
        notifyTaskSubscribersVo.setPerformingAccountSessionId(performingAccountSessionId);
        taskReachOutService.notifyTaskSubscribers(notifyTaskSubscribersVo);
    }
}

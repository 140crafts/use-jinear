package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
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
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TaskActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-owner";
    private static final String PERFORMER_TIME_ZONE = "Europe/Istanbul";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String CHECKLIST_ID = "checklist-1";
    private static final String CHECKLIST_ITEM_ID = "checklist-item-1";
    private static final String BOARD_ID = "board-1";
    private static final String MEDIA_ID = "media-1";
    private static final String COMMENT_ID = "comment-1";
    private static final String REMINDER_ID = "reminder-1";
    private static final String OTHER_REMINDER_ID = "reminder-2";
    private static final ZonedDateTime OLD_DATE = ZonedDateTime.parse("2026-12-08T09:30:00+03:00");
    private static final ZonedDateTime NEW_DATE = ZonedDateTime.parse("2026-12-11T18:00:00Z");

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Mock
    private TaskReachOutService taskReachOutService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;
    @Captor
    private ArgumentCaptor<NotifyTaskSubscribersVo> notifyTaskSubscribersVoCaptor;

    private TaskActivityService taskActivityService;

    @BeforeEach
    void setUp() {
        taskActivityService = new TaskActivityService(
                workspaceActivityService,
                taskReachOutService
        );
    }

    @Test
    void should_create_task_initialized_activity_and_notify_subscribers() {
        TaskDto taskDto = buildTask();
        taskDto.setTitle("Write release notes");

        taskActivityService.initializeNewTaskActivity(PERFORMED_BY, SESSION_ID, taskDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_INITIALIZED, null, "Write release notes");
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = captureNotification();
        assertThat(notifyTaskSubscribersVo.getTaskDto()).isSameAs(taskDto);
        assertThat(notifyTaskSubscribersVo.getWorkspaceActivityType()).isEqualTo(WorkspaceActivityType.TASK_INITIALIZED);
        assertThat(notifyTaskSubscribersVo.getPerformingAccountSessionId()).isEqualTo(SESSION_ID);
        assertThat(notifyTaskSubscribersVo.getCustomFieldName()).isNull();
    }

    @Test
    void should_create_edit_title_activity_with_old_and_new_title() {
        TaskDto before = buildTask();
        before.setTitle("Old title");
        TaskDto after = buildTask();
        after.setTitle("New title");

        taskActivityService.initializeEditTitleActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.EDIT_TASK_TITLE, "Old title", "New title");
        assertNotified(after, WorkspaceActivityType.EDIT_TASK_TITLE);
    }

    @Test
    void should_create_edit_description_activity_with_old_and_new_rich_text_ids() {
        TaskDto before = buildTask();
        before.setDescription(buildRichText("rich-text-old"));
        TaskDto after = buildTask();
        after.setDescription(buildRichText("rich-text-new"));

        taskActivityService.initializeEditDescriptionActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.EDIT_TASK_DESC, "rich-text-old", "rich-text-new");
        assertNotified(after, WorkspaceActivityType.EDIT_TASK_DESC);
    }

    @Test
    void should_leave_old_state_empty_when_task_had_no_description() {
        TaskDto before = buildTask();
        TaskDto after = buildTask();
        after.setDescription(buildRichText("rich-text-new"));

        taskActivityService.initializeEditDescriptionActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.EDIT_TASK_DESC, null, "rich-text-new");
    }

    @Test
    void should_create_status_update_activity_with_old_and_new_status_ids() {
        TaskDto before = buildTask();
        before.setWorkflowStatusId("status-backlog");
        TaskDto after = buildTask();
        after.setWorkflowStatusId("status-started");

        taskActivityService.initializeStatusUpdateActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS, "status-backlog", "status-started");
        assertNotified(after, WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
    }

    @Test
    void should_create_topic_update_activity_with_old_and_new_topic_ids() {
        TaskDto before = buildTask();
        TaskDto after = buildTask();
        after.setTopicId("topic-1");

        taskActivityService.initializeTopicUpdateActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_UPDATE_TOPIC, null, "topic-1");
        assertNotified(after, WorkspaceActivityType.TASK_UPDATE_TOPIC);
    }

    @Test
    void should_create_assigned_and_due_date_activities_with_precise_dates_in_utc_and_other_dates_as_days() {
        TaskDto before = buildTask();
        before.setAssignedDate(OLD_DATE);
        before.setHasPreciseAssignedDate(true);
        before.setDueDate(OLD_DATE);
        before.setHasPreciseDueDate(false);
        TaskDto after = buildTask();
        after.setAssignedDate(NEW_DATE);
        after.setHasPreciseAssignedDate(true);
        after.setDueDate(NEW_DATE);
        after.setHasPreciseDueDate(false);

        taskActivityService.initializeDatesUpdateActivity(PERFORMED_BY, SESSION_ID, before, after, PERFORMER_TIME_ZONE);

        verify(workspaceActivityService, times(2)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        assertThat(workspaceActivityCreateVoCaptor.getAllValues())
                .extracting(WorkspaceActivityCreateVo::getType, WorkspaceActivityCreateVo::getOldState, WorkspaceActivityCreateVo::getNewState)
                .containsExactly(
                        tuple(WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE, "2026-12-08T06:30:00Z", "2026-12-11T18:00:00Z"),
                        tuple(WorkspaceActivityType.TASK_CHANGE_DUE_DATE, "2026-12-08", "2026-12-11"));
        verify(taskReachOutService, times(2)).notifyTaskSubscribers(notifyTaskSubscribersVoCaptor.capture());
        assertThat(notifyTaskSubscribersVoCaptor.getAllValues())
                .extracting(NotifyTaskSubscribersVo::getWorkspaceActivityType)
                .containsExactly(WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
    }

    @Test
    void should_create_activities_without_notification_and_return_their_types() {
        TaskDto before = buildTask();
        before.setAssignedDate(OLD_DATE);
        TaskDto after = buildTask();
        after.setAssignedDate(OLD_DATE);
        after.setDueDate(NEW_DATE);

        WorkspaceActivityType statusActivityType = taskActivityService.initializeStatusUpdateActivityWithoutNotification(PERFORMED_BY, SESSION_ID, before, after);
        WorkspaceActivityType topicActivityType = taskActivityService.initializeTopicUpdateActivityWithoutNotification(PERFORMED_BY, SESSION_ID, before, after);
        WorkspaceActivityType assigneeActivityType = taskActivityService.initializeAssigneeUpdateActivityWithoutNotification(PERFORMED_BY, SESSION_ID, before, after);
        List<WorkspaceActivityType> dateActivityTypes = taskActivityService.initializeDatesUpdateActivitiesWithoutNotification(PERFORMED_BY, SESSION_ID, before, after, PERFORMER_TIME_ZONE);

        assertThat(statusActivityType).isEqualTo(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
        assertThat(topicActivityType).isEqualTo(WorkspaceActivityType.TASK_UPDATE_TOPIC);
        assertThat(assigneeActivityType).isEqualTo(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE);
        assertThat(dateActivityTypes).containsExactly(WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
        verify(workspaceActivityService, times(4)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        assertThat(workspaceActivityCreateVoCaptor.getAllValues())
                .extracting(WorkspaceActivityCreateVo::getType)
                .containsExactly(statusActivityType, topicActivityType, assigneeActivityType, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
        verifyNoInteractions(taskReachOutService);
    }

    @Test
    void should_create_no_date_activity_when_dates_did_not_change() {
        TaskDto before = buildTask();
        before.setAssignedDate(OLD_DATE);
        before.setDueDate(NEW_DATE);
        TaskDto after = buildTask();
        after.setAssignedDate(OLD_DATE);
        after.setDueDate(NEW_DATE);

        taskActivityService.initializeDatesUpdateActivity(PERFORMED_BY, SESSION_ID, before, after, PERFORMER_TIME_ZONE);

        verifyNoInteractions(workspaceActivityService, taskReachOutService);
    }

    @Test
    void should_create_no_date_activity_when_the_same_day_comes_in_another_time_zone() {
        ZonedDateTime startOfDayInUtc = ZonedDateTime.parse("2026-12-07T21:00:00Z");
        TaskDto before = buildTask();
        before.setAssignedDate(startOfDayInUtc.withZoneSameInstant(ZoneId.of("GMT+3")));
        TaskDto after = buildTask();
        after.setAssignedDate(startOfDayInUtc);

        taskActivityService.initializeDatesUpdateActivity(PERFORMED_BY, SESSION_ID, before, after, PERFORMER_TIME_ZONE);

        verifyNoInteractions(workspaceActivityService, taskReachOutService);
    }

    @Test
    void should_create_date_activity_with_the_days_of_the_time_zone_of_the_performer() {
        TaskDto before = buildTask();
        before.setDueDate(ZonedDateTime.parse("2026-12-07T21:00:00Z"));
        TaskDto after = buildTask();
        after.setDueDate(ZonedDateTime.parse("2026-12-10T21:00:00Z"));

        taskActivityService.initializeDatesUpdateActivity(PERFORMED_BY, SESSION_ID, before, after, PERFORMER_TIME_ZONE);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CHANGE_DUE_DATE, "2026-12-08", "2026-12-11");
    }

    @Test
    void should_create_only_due_date_activity_when_due_date_is_removed() {
        TaskDto before = buildTask();
        before.setAssignedDate(OLD_DATE);
        before.setDueDate(NEW_DATE);
        TaskDto after = buildTask();
        after.setAssignedDate(OLD_DATE);

        taskActivityService.initializeDatesUpdateActivity(PERFORMED_BY, SESSION_ID, before, after, PERFORMER_TIME_ZONE);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CHANGE_DUE_DATE, "2026-12-11", null);
        assertNotified(after, WorkspaceActivityType.TASK_CHANGE_DUE_DATE);
    }

    @Test
    void should_create_assignee_update_activity_with_old_and_new_assignee() {
        TaskDto before = buildTask();
        before.setAssignedTo("account-member");
        TaskDto after = buildTask();

        taskActivityService.initializeAssigneeUpdateActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CHANGE_ASSIGNEE, "account-member", null);
        assertNotified(after, WorkspaceActivityType.TASK_CHANGE_ASSIGNEE);
    }

    @Test
    void should_create_collaborator_update_activity_with_joined_account_ids() {
        TaskCollaboratorDto firstCollaborator = buildCollaborator("account-1");
        TaskCollaboratorDto secondCollaborator = buildCollaborator("account-2");
        TaskCollaboratorDto thirdCollaborator = buildCollaborator("account-3");
        List<TaskCollaboratorDto> collaboratorsBefore = List.of(firstCollaborator, secondCollaborator);
        Set<TaskCollaboratorDto> collaboratorsAfter = Set.of(thirdCollaborator);
        TaskDto before = buildTask();
        before.setTaskCollaborators(new LinkedHashSet<>(collaboratorsBefore));
        TaskDto after = buildTask();
        after.setTaskCollaborators(collaboratorsAfter);

        taskActivityService.initializeCollaboratorUpdateActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST, "account-1,account-2", "account-3");
        assertNotified(after, WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST);
    }

    @Test
    void should_create_collaborator_update_activity_with_empty_old_state_when_task_had_no_collaborators() {
        TaskCollaboratorDto collaborator = buildCollaborator("account-1");
        Set<TaskCollaboratorDto> collaboratorsAfter = Set.of(collaborator);
        TaskDto before = buildTask();
        TaskDto after = buildTask();
        after.setTaskCollaborators(collaboratorsAfter);

        taskActivityService.initializeCollaboratorUpdateActivity(PERFORMED_BY, SESSION_ID, before, after);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST, "", "account-1");
    }

    @Test
    void should_create_new_comment_activity_with_comment_id() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeNewCommentActivity(PERFORMED_BY, SESSION_ID, COMMENT_ID, taskDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_NEW_COMMENT, null, COMMENT_ID);
        assertNotified(taskDto, WorkspaceActivityType.TASK_NEW_COMMENT);
    }

    @Test
    void should_create_checklist_initialized_activity_related_to_checklist() {
        TaskDto taskDto = buildTask();
        ChecklistDto checklistDto = buildChecklist("Release steps");

        taskActivityService.initializeChecklistCreateActivity(PERFORMED_BY, SESSION_ID, taskDto, checklistDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ID, WorkspaceActivityType.CHECKLIST_INITIALIZED, null, CHECKLIST_ID);
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_INITIALIZED);
    }

    @Test
    void should_create_checklist_removed_activity_related_to_checklist() {
        TaskDto taskDto = buildTask();
        ChecklistDto checklistDto = buildChecklist("Release steps");

        taskActivityService.initializeChecklistRemovedActivity(PERFORMED_BY, SESSION_ID, taskDto, checklistDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ID, WorkspaceActivityType.CHECKLIST_REMOVED, CHECKLIST_ID, null);
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_REMOVED);
    }

    @Test
    void should_create_checklist_title_changed_activity_with_old_and_new_title() {
        TaskDto taskDto = buildTask();
        ChecklistDto oldChecklist = buildChecklist("Old steps");
        ChecklistDto newChecklist = buildChecklist("New steps");

        taskActivityService.initializeChecklistTitleChangedActivity(PERFORMED_BY, SESSION_ID, taskDto, oldChecklist, newChecklist);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ID, WorkspaceActivityType.CHECKLIST_TITLE_CHANGED, "Old steps", "New steps");
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_TITLE_CHANGED);
    }

    @Test
    void should_create_checklist_item_checked_status_activity_with_old_and_new_status() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeChecklistItemCheckedStatusChangedActivity(PERFORMED_BY, SESSION_ID, taskDto, CHECKLIST_ITEM_ID, false, true);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ITEM_ID, WorkspaceActivityType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED, "false", "true");
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED);
    }

    @Test
    void should_create_checklist_item_label_activity_with_old_and_new_label() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeChecklistItemLabelChangedActivity(PERFORMED_BY, SESSION_ID, taskDto, CHECKLIST_ITEM_ID, "Old label", "New label");

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ITEM_ID, WorkspaceActivityType.CHECKLIST_ITEM_LABEL_CHANGED, "Old label", "New label");
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_ITEM_LABEL_CHANGED);
    }

    @Test
    void should_create_checklist_item_removed_activity_related_to_item() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeChecklistItemRemovedActivity(PERFORMED_BY, SESSION_ID, taskDto, CHECKLIST_ITEM_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ITEM_ID, WorkspaceActivityType.CHECKLIST_ITEM_REMOVED, null, null);
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_ITEM_REMOVED);
    }

    @Test
    void should_create_checklist_item_initialized_activity_related_to_item() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeChecklistItemInitializedActivity(PERFORMED_BY, SESSION_ID, taskDto, CHECKLIST_ITEM_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, CHECKLIST_ITEM_ID, WorkspaceActivityType.CHECKLIST_ITEM_INITIALIZED, null, null);
        assertNotified(taskDto, WorkspaceActivityType.CHECKLIST_ITEM_INITIALIZED);
    }

    @Test
    void should_create_task_added_to_board_activity_with_board_id() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeTaskAddedToTaskBoardActivity(PERFORMED_BY, SESSION_ID, taskDto, BOARD_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, BOARD_ID, WorkspaceActivityType.TASK_BOARD_ENTRY_INIT, null, null);
        assertThat(workspaceActivityCreateVo.getBoardId()).isEqualTo(BOARD_ID);
        assertNotified(taskDto, WorkspaceActivityType.TASK_BOARD_ENTRY_INIT);
    }

    @Test
    void should_create_task_removed_from_board_activity_with_board_id() {
        TaskBoardEntryDto taskBoardEntryDto = buildBoardEntry();
        TaskDto taskDto = taskBoardEntryDto.getTask();

        taskActivityService.initializeTaskRemovedFromTaskBoardActivity(PERFORMED_BY, SESSION_ID, taskBoardEntryDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, BOARD_ID, WorkspaceActivityType.TASK_BOARD_ENTRY_REMOVED, null, null);
        assertThat(workspaceActivityCreateVo.getBoardId()).isEqualTo(BOARD_ID);
        assertNotified(taskDto, WorkspaceActivityType.TASK_BOARD_ENTRY_REMOVED);
    }

    @Test
    void should_create_task_order_changed_on_board_activity_with_board_id() {
        TaskBoardEntryDto taskBoardEntryDto = buildBoardEntry();
        TaskDto taskDto = taskBoardEntryDto.getTask();

        taskActivityService.initializeTaskOrderChangedOnTaskBoardActivity(PERFORMED_BY, SESSION_ID, taskBoardEntryDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, BOARD_ID, WorkspaceActivityType.TASK_BOARD_ENTRY_ORDER_CHANGE, null, null);
        assertThat(workspaceActivityCreateVo.getBoardId()).isEqualTo(BOARD_ID);
        assertNotified(taskDto, WorkspaceActivityType.TASK_BOARD_ENTRY_ORDER_CHANGE);
    }

    @Test
    void should_create_attachment_added_activity_related_to_media() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeTaskAttachmentAddedActivity(PERFORMED_BY, SESSION_ID, taskDto, MEDIA_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, MEDIA_ID, WorkspaceActivityType.ATTACHMENT_ADDED, null, null);
        assertNotified(taskDto, WorkspaceActivityType.ATTACHMENT_ADDED);
    }

    @Test
    void should_create_attachment_deleted_activity_related_to_media() {
        TaskDto taskDto = buildTask();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setMediaId(MEDIA_ID);

        taskActivityService.initializeTaskAttachmentDeletedActivity(PERFORMED_BY, SESSION_ID, taskDto, accessibleMediaDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, MEDIA_ID, WorkspaceActivityType.ATTACHMENT_DELETED, null, null);
        assertNotified(taskDto, WorkspaceActivityType.ATTACHMENT_DELETED);
    }

    @Test
    void should_create_comment_deleted_activity_with_comment_id_and_not_notify_subscribers() {
        TaskDto taskDto = buildTask();

        taskActivityService.initializeTaskCommentDeletedActivity(PERFORMED_BY, SESSION_ID, taskDto, COMMENT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTaskActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_COMMENT_DELETED, COMMENT_ID, null);
        verifyNoInteractions(taskReachOutService);
    }

    @Test
    void should_create_attachment_visibility_changed_activity_with_old_and_new_visibility_and_not_notify_subscribers() {
        TaskDto taskDto = buildTask();
        MediaDto mediaDtoBeforeChange = buildMedia(MediaVisibilityType.PRIVATE);

        taskActivityService.initializeTaskAttachmentVisibilityChangedActivity(PERFORMED_BY, SESSION_ID, taskDto, mediaDtoBeforeChange, MediaVisibilityType.PUBLIC);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, MEDIA_ID, WorkspaceActivityType.ATTACHMENT_VISIBILITY_CHANGED, "PRIVATE", "PUBLIC");
        verifyNoInteractions(taskReachOutService);
    }

    @Test
    void should_not_create_attachment_visibility_changed_activity_when_visibility_is_the_same() {
        TaskDto taskDto = buildTask();
        MediaDto mediaDtoBeforeChange = buildMedia(MediaVisibilityType.PUBLIC);

        taskActivityService.initializeTaskAttachmentVisibilityChangedActivity(PERFORMED_BY, SESSION_ID, taskDto, mediaDtoBeforeChange, MediaVisibilityType.PUBLIC);

        verifyNoInteractions(workspaceActivityService, taskReachOutService);
    }

    @Test
    void should_create_one_reminder_initialized_activity_for_each_reminder_and_not_notify_subscribers() {
        TaskDto taskDto = buildTask();
        ReminderDto reminderDto = buildReminder(REMINDER_ID);
        ReminderDto otherReminderDto = buildReminder(OTHER_REMINDER_ID);
        List<ReminderDto> reminderDtos = List.of(reminderDto, otherReminderDto);

        taskActivityService.initializeTaskRemindersInitializedActivities(PERFORMED_BY, SESSION_ID, taskDto, reminderDtos);

        verify(workspaceActivityService, times(2)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = workspaceActivityCreateVoCaptor.getAllValues();
        assertActivity(workspaceActivityCreateVos.getFirst(), REMINDER_ID, WorkspaceActivityType.TASK_REMINDER_INITIALIZED, null, null);
        assertActivity(workspaceActivityCreateVos.getLast(), OTHER_REMINDER_ID, WorkspaceActivityType.TASK_REMINDER_INITIALIZED, null, null);
        verifyNoInteractions(taskReachOutService);
    }

    @Test
    void should_create_reminder_removed_activity_related_to_reminder_and_not_notify_subscribers() {
        TaskDto taskDto = buildTask();
        TaskReminderDto taskReminderDto = new TaskReminderDto();
        taskReminderDto.setReminderId(REMINDER_ID);

        taskActivityService.initializeTaskReminderRemovedActivity(PERFORMED_BY, SESSION_ID, taskDto, taskReminderDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertActivity(workspaceActivityCreateVo, REMINDER_ID, WorkspaceActivityType.TASK_REMINDER_REMOVED, null, null);
        verifyNoInteractions(taskReachOutService);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private NotifyTaskSubscribersVo captureNotification() {
        verify(taskReachOutService).notifyTaskSubscribers(notifyTaskSubscribersVoCaptor.capture());
        return notifyTaskSubscribersVoCaptor.getValue();
    }

    private void assertNotified(TaskDto taskDto, WorkspaceActivityType workspaceActivityType) {
        NotifyTaskSubscribersVo notifyTaskSubscribersVo = captureNotification();
        assertThat(notifyTaskSubscribersVo.getTaskDto()).isSameAs(taskDto);
        assertThat(notifyTaskSubscribersVo.getWorkspaceActivityType()).isEqualTo(workspaceActivityType);
        assertThat(notifyTaskSubscribersVo.getPerformingAccountSessionId()).isEqualTo(SESSION_ID);
    }

    private void assertTaskActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType workspaceActivityType, String oldState, String newState) {
        assertActivity(workspaceActivityCreateVo, TASK_ID, workspaceActivityType, oldState, newState);
    }

    private void assertActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, String relatedObjectId, WorkspaceActivityType workspaceActivityType, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(relatedObjectId);
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(workspaceActivityType);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
    }

    private TaskDto buildTask() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(PROJECT_ID);
        return taskDto;
    }

    private MediaDto buildMedia(MediaVisibilityType mediaVisibilityType) {
        MediaDto mediaDto = new MediaDto();
        mediaDto.setMediaId(MEDIA_ID);
        mediaDto.setVisibility(mediaVisibilityType);
        return mediaDto;
    }

    private ReminderDto buildReminder(String reminderId) {
        ReminderDto reminderDto = new ReminderDto();
        reminderDto.setReminderId(reminderId);
        return reminderDto;
    }

    private RichTextDto buildRichText(String richTextId) {
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setRichTextId(richTextId);
        return richTextDto;
    }

    private TaskCollaboratorDto buildCollaborator(String accountId) {
        TaskCollaboratorDto taskCollaboratorDto = new TaskCollaboratorDto();
        taskCollaboratorDto.setAccountId(accountId);
        return taskCollaboratorDto;
    }

    private ChecklistDto buildChecklist(String title) {
        ChecklistDto checklistDto = new ChecklistDto();
        checklistDto.setChecklistId(CHECKLIST_ID);
        checklistDto.setTitle(title);
        return checklistDto;
    }

    private TaskBoardEntryDto buildBoardEntry() {
        TaskDto taskDto = buildTask();
        TaskBoardEntryDto taskBoardEntryDto = new TaskBoardEntryDto();
        taskBoardEntryDto.setTaskBoardId(BOARD_ID);
        taskBoardEntryDto.setTask(taskDto);
        return taskBoardEntryDto;
    }

    @Test
    void should_create_custom_field_activity_with_both_states_and_give_field_name_to_subscriber_notification() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-1");
        taskDto.setWorkspaceId("ws-1");
        taskDto.setProjectId("project-1");
        String oldState = "{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[]}";
        String newState = "{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[{\"optionIdOrAccountId\":\"size-m\",\"label\":\"M\"}]}";

        taskActivityService.initializeCustomFieldUpdateActivity("caller", "session-1", taskDto, "field-1", "Size", oldState, newState);

        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        assertThat(workspaceActivityCreateVoCaptor.getValue().getType()).isEqualTo(WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        assertThat(workspaceActivityCreateVoCaptor.getValue().getRelatedObjectId()).isEqualTo("field-1");
        assertThat(workspaceActivityCreateVoCaptor.getValue().getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVoCaptor.getValue().getNewState()).isEqualTo(newState);
        verify(taskReachOutService).notifyTaskSubscribers(notifyTaskSubscribersVoCaptor.capture());
        assertThat(notifyTaskSubscribersVoCaptor.getValue().getWorkspaceActivityType()).isEqualTo(WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD);
        assertThat(notifyTaskSubscribersVoCaptor.getValue().getPerformingAccountSessionId()).isEqualTo("session-1");
        assertThat(notifyTaskSubscribersVoCaptor.getValue().getCustomFieldName()).isEqualTo("Size");
    }
}

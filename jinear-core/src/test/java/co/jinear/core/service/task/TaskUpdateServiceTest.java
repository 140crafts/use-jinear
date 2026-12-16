package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDtoConverter;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.richtext.InitializeRichTextVo;
import co.jinear.core.model.vo.richtext.UpdateRichTextVo;
import co.jinear.core.model.vo.task.TaskAssigneeUpdateVo;
import co.jinear.core.model.vo.task.TaskDatesUpdateVo;
import co.jinear.core.model.vo.task.TaskDescriptionUpdateVo;
import co.jinear.core.model.vo.task.TaskSubscriptionInitializeVo;
import co.jinear.core.model.vo.task.TaskTitleUpdateVo;
import co.jinear.core.repository.TaskRepository;
import co.jinear.core.service.richtext.RichTextInitializeService;
import co.jinear.core.service.task.reminder.TaskReminderDateUpdateService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.task.subscription.TaskSubscriptionOperationService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicSequenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskUpdateServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String TITLE = "Write release notes";
    private static final String DESCRIPTION = "<p>All changes since the last release</p>";
    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String STARTED_STATUS_ID = "status-started";
    private static final String COMPLETED_STATUS_ID = "status-completed";
    private static final String CANCELLED_STATUS_ID = "status-cancelled";
    private static final String REMINDERS_PASSIVE_ID = "passive-reminders";
    private static final String TOPIC_ID = "topic-1";
    private static final Integer NEXT_TOPIC_TAG_NO = 8;
    private static final String ASSIGNEE_ID = "account-member";
    private static final String PROJECT_ID = "project-1";
    private static final String MILESTONE_ID = "milestone-1";
    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2026-12-08T09:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-10T17:00:00Z");

    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TeamWorkflowStatusRetrieveService workflowStatusRetrieveService;
    @Mock
    private RichTextInitializeService richTextInitializeService;
    @Mock
    private TaskLockService taskLockService;
    @Mock
    private TopicSequenceService topicSequenceService;
    @Mock
    private TaskSubscriptionConverter taskSubscriptionConverter;
    @Mock
    private TaskSubscriptionOperationService taskSubscriptionOperationService;
    @Mock
    private TaskReminderDateUpdateService taskReminderDateUpdateService;
    @Mock
    private TaskReminderOperationService taskReminderOperationService;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private TaskDtoConverter taskDtoConverter;
    @Captor
    private ArgumentCaptor<UpdateRichTextVo> updateRichTextVoCaptor;
    @Captor
    private ArgumentCaptor<InitializeRichTextVo> initializeRichTextVoCaptor;

    private TaskUpdateService taskUpdateService;

    @BeforeEach
    void setUp() {
        taskUpdateService = new TaskUpdateService(
                taskRetrieveService,
                taskRepository,
                workflowStatusRetrieveService,
                richTextInitializeService,
                taskLockService,
                topicSequenceService,
                taskSubscriptionConverter,
                taskSubscriptionOperationService,
                taskReminderDateUpdateService,
                taskReminderOperationService,
                taskFtsRefreshService,
                taskDtoConverter
        );
    }

    @Test
    void should_save_new_title_and_mark_search_index_dirty() {
        TaskTitleUpdateVo taskTitleUpdateVo = new TaskTitleUpdateVo();
        taskTitleUpdateVo.setTaskId(TASK_ID);
        taskTitleUpdateVo.setTitle(TITLE);
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskUpdateService.updateTaskTitle(taskTitleUpdateVo);

        assertThat(result).isSameAs(taskDto);
        assertThat(task.getTitle()).isEqualTo(TITLE);
        InOrder inOrder = inOrder(taskRetrieveService, taskRepository, taskFtsRefreshService, taskDtoConverter);
        inOrder.verify(taskRetrieveService).retrieveEntity(TASK_ID);
        inOrder.verify(taskRepository).save(task);
        inOrder.verify(taskFtsRefreshService).markDirty();
        inOrder.verify(taskDtoConverter).map(task);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_title_of_unknown_task_is_updated() {
        TaskTitleUpdateVo taskTitleUpdateVo = new TaskTitleUpdateVo();
        taskTitleUpdateVo.setTaskId(TASK_ID);
        taskTitleUpdateVo.setTitle(TITLE);
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskUpdateService.updateTaskTitle(taskTitleUpdateVo))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskRepository, taskFtsRefreshService);
    }

    @Test
    void should_update_existing_description_historically() {
        TaskDescriptionUpdateVo taskDescriptionUpdateVo = buildDescriptionUpdateVo();
        RichTextDto oldDescription = new RichTextDto();
        oldDescription.setRichTextId(RICH_TEXT_ID);
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setDescription(oldDescription);
        RichTextDto newDescription = new RichTextDto();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(richTextInitializeService.historicallyUpdateRichTextBody(any(UpdateRichTextVo.class))).thenReturn(newDescription);

        TaskDto result = taskUpdateService.updateTaskDescription(taskDescriptionUpdateVo);

        assertThat(result).isSameAs(taskDto);
        assertThat(result.getDescription()).isSameAs(newDescription);
        verify(richTextInitializeService).historicallyUpdateRichTextBody(updateRichTextVoCaptor.capture());
        UpdateRichTextVo updateRichTextVo = updateRichTextVoCaptor.getValue();
        assertThat(updateRichTextVo.getRichTextId()).isEqualTo(RICH_TEXT_ID);
        assertThat(updateRichTextVo.getValue()).isEqualTo(DESCRIPTION);
        assertThat(updateRichTextVo.getType()).isEqualTo(RichTextType.TASK_DETAIL);
        verify(richTextInitializeService, never()).initializeRichText(any(InitializeRichTextVo.class));
        verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_initialize_description_when_task_has_none() {
        TaskDescriptionUpdateVo taskDescriptionUpdateVo = buildDescriptionUpdateVo();
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        RichTextDto newDescription = new RichTextDto();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(taskDto);
        when(richTextInitializeService.initializeRichText(any(InitializeRichTextVo.class))).thenReturn(newDescription);

        TaskDto result = taskUpdateService.updateTaskDescription(taskDescriptionUpdateVo);

        assertThat(result.getDescription()).isSameAs(newDescription);
        verify(richTextInitializeService).initializeRichText(initializeRichTextVoCaptor.capture());
        InitializeRichTextVo initializeRichTextVo = initializeRichTextVoCaptor.getValue();
        assertThat(initializeRichTextVo.getRelatedObjectId()).isEqualTo(TASK_ID);
        assertThat(initializeRichTextVo.getValue()).isEqualTo(DESCRIPTION);
        assertThat(initializeRichTextVo.getType()).isEqualTo(RichTextType.TASK_DETAIL);
        verify(richTextInitializeService, never()).historicallyUpdateRichTextBody(any(UpdateRichTextVo.class));
        verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_answer_with_new_workflow_status_not_the_one_loaded_before_it() {
        TeamWorkflowStatusDto startedStatus = buildStatus("Started", TeamWorkflowStateGroup.STARTED);
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        updateTaskWorkflowDto.setTaskDto(taskDto);
        when(workflowStatusRetrieveService.retrieve(STARTED_STATUS_ID)).thenReturn(startedStatus);
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(taskDtoConverter.map(taskDto, null)).thenReturn(updateTaskWorkflowDto);

        UpdateTaskWorkflowDto result = taskUpdateService.updateTaskWorkflow(TASK_ID, STARTED_STATUS_ID);

        assertThat(result.getTaskDto().getWorkflowStatus()).isSameAs(startedStatus);
        assertThat(task.getWorkflowStatusId()).isEqualTo(STARTED_STATUS_ID);
        verifyNoInteractions(taskReminderOperationService);
    }

    @Test
    void should_passivize_reminders_when_task_is_completed() {
        TeamWorkflowStatusDto completedStatus = buildStatus("Done", TeamWorkflowStateGroup.COMPLETED);
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        when(workflowStatusRetrieveService.retrieve(COMPLETED_STATUS_ID)).thenReturn(completedStatus);
        when(taskReminderOperationService.passivizeAllWithRelatedTask(TASK_ID)).thenReturn(REMINDERS_PASSIVE_ID);
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(taskDtoConverter.map(taskDto, REMINDERS_PASSIVE_ID)).thenReturn(updateTaskWorkflowDto);

        UpdateTaskWorkflowDto result = taskUpdateService.updateTaskWorkflow(TASK_ID, COMPLETED_STATUS_ID);

        assertThat(result).isSameAs(updateTaskWorkflowDto);
        InOrder inOrder = inOrder(workflowStatusRetrieveService, taskReminderOperationService, taskRetrieveService, taskRepository);
        inOrder.verify(workflowStatusRetrieveService).retrieve(COMPLETED_STATUS_ID);
        inOrder.verify(taskReminderOperationService).passivizeAllWithRelatedTask(TASK_ID);
        inOrder.verify(taskRetrieveService).retrieveEntity(TASK_ID);
        inOrder.verify(taskRepository).save(task);
    }

    @Test
    void should_passivize_reminders_when_task_is_cancelled() {
        TeamWorkflowStatusDto cancelledStatus = buildStatus("Cancelled", TeamWorkflowStateGroup.CANCELLED);
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        UpdateTaskWorkflowDto updateTaskWorkflowDto = new UpdateTaskWorkflowDto();
        when(workflowStatusRetrieveService.retrieve(CANCELLED_STATUS_ID)).thenReturn(cancelledStatus);
        when(taskReminderOperationService.passivizeAllWithRelatedTask(TASK_ID)).thenReturn(REMINDERS_PASSIVE_ID);
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(taskDtoConverter.map(taskDto, REMINDERS_PASSIVE_ID)).thenReturn(updateTaskWorkflowDto);

        UpdateTaskWorkflowDto result = taskUpdateService.updateTaskWorkflow(TASK_ID, CANCELLED_STATUS_ID);

        assertThat(result).isSameAs(updateTaskWorkflowDto);
    }

    @Test
    void should_lock_topic_and_give_next_topic_tag_number_when_topic_is_set() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(topicSequenceService.incrementTopicSequence(TOPIC_ID)).thenReturn(NEXT_TOPIC_TAG_NO);
        when(taskRepository.saveAndFlush(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskUpdateService.updateTaskTopic(TASK_ID, TOPIC_ID);

        assertThat(result).isSameAs(taskDto);
        assertThat(task.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(task.getTopicTagNo()).isEqualTo(NEXT_TOPIC_TAG_NO);
        InOrder inOrder = inOrder(taskRetrieveService, taskLockService, topicSequenceService, taskRepository);
        inOrder.verify(taskRetrieveService).retrieveEntity(TASK_ID);
        inOrder.verify(taskLockService).lockTopicForTaskInitialization(TOPIC_ID);
        inOrder.verify(topicSequenceService).incrementTopicSequence(TOPIC_ID);
        inOrder.verify(taskRepository).saveAndFlush(task);
        inOrder.verify(taskLockService).unlockTopicForTaskInitialization(TOPIC_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_clear_topic_and_topic_tag_number_without_lock_when_topic_is_removed() {
        Task task = new Task();
        task.setTopicId(TOPIC_ID);
        task.setTopicTagNo(NEXT_TOPIC_TAG_NO);
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.saveAndFlush(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        taskUpdateService.updateTaskTopic(TASK_ID, null);

        assertThat(task.getTopicId()).isNull();
        assertThat(task.getTopicTagNo()).isNull();
        verifyNoInteractions(taskLockService, topicSequenceService);
    }

    @Test
    void should_unlock_topic_when_topic_update_fails() {
        Task task = new Task();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(topicSequenceService.incrementTopicSequence(TOPIC_ID)).thenReturn(NEXT_TOPIC_TAG_NO);
        when(taskRepository.saveAndFlush(task)).thenThrow(new DataIntegrityViolationException("duplicate topic tag"));

        assertThatThrownBy(() -> taskUpdateService.updateTaskTopic(TASK_ID, TOPIC_ID))
                .isInstanceOf(DataIntegrityViolationException.class);

        verify(taskLockService).unlockTopicForTaskInitialization(TOPIC_ID);
    }

    @Test
    void should_save_dates_and_move_related_reminders() {
        TaskDatesUpdateVo taskDatesUpdateVo = new TaskDatesUpdateVo();
        taskDatesUpdateVo.setTaskId(TASK_ID);
        taskDatesUpdateVo.setAssignedDate(ASSIGNED_DATE);
        taskDatesUpdateVo.setDueDate(DUE_DATE);
        taskDatesUpdateVo.setHasPreciseAssignedDate(true);
        taskDatesUpdateVo.setHasPreciseDueDate(false);
        Task task = new Task();
        task.setTaskId(TASK_ID);
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskUpdateService.updateTaskDates(taskDatesUpdateVo);

        assertThat(result).isSameAs(taskDto);
        assertThat(task.getAssignedDate()).isEqualTo(ASSIGNED_DATE);
        assertThat(task.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(task.getHasPreciseAssignedDate()).isTrue();
        assertThat(task.getHasPreciseDueDate()).isFalse();
        InOrder inOrder = inOrder(taskRepository, taskReminderDateUpdateService);
        inOrder.verify(taskRepository).save(task);
        inOrder.verify(taskReminderDateUpdateService).updateTaskReminderWithTypeIfExists(TASK_ID, TaskReminderType.ASSIGNED_DATE, ASSIGNED_DATE);
        inOrder.verify(taskReminderDateUpdateService).updateTaskReminderWithTypeIfExists(TASK_ID, TaskReminderType.DUE_DATE, DUE_DATE);
    }

    @Test
    void should_save_assignee_and_subscribe_assignee() {
        TaskAssigneeUpdateVo taskAssigneeUpdateVo = new TaskAssigneeUpdateVo();
        taskAssigneeUpdateVo.setTaskId(TASK_ID);
        taskAssigneeUpdateVo.setAssigneeId(ASSIGNEE_ID);
        Task task = new Task();
        task.setTaskId(TASK_ID);
        TaskDto taskDto = new TaskDto();
        TaskSubscriptionInitializeVo assigneeSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskSubscriptionConverter.map(ASSIGNEE_ID, TASK_ID)).thenReturn(assigneeSubscriptionInitializeVo);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskUpdateService.updateTaskAssignee(taskAssigneeUpdateVo);

        assertThat(result).isSameAs(taskDto);
        assertThat(task.getAssignedTo()).isEqualTo(ASSIGNEE_ID);
        InOrder inOrder = inOrder(taskRepository, taskSubscriptionOperationService, taskFtsRefreshService);
        inOrder.verify(taskRepository).save(task);
        inOrder.verify(taskSubscriptionOperationService).initializeTaskSubscription(assigneeSubscriptionInitializeVo);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_unassign_task_without_subscription() {
        TaskAssigneeUpdateVo taskAssigneeUpdateVo = new TaskAssigneeUpdateVo();
        taskAssigneeUpdateVo.setTaskId(TASK_ID);
        Task task = new Task();
        task.setTaskId(TASK_ID);
        task.setAssignedTo(ASSIGNEE_ID);
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        taskUpdateService.updateTaskAssignee(taskAssigneeUpdateVo);

        assertThat(task.getAssignedTo()).isNull();
        verifyNoInteractions(taskSubscriptionConverter, taskSubscriptionOperationService);
        verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_save_project_and_milestone_when_both_are_given() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, PROJECT_ID, MILESTONE_ID);

        assertThat(result).isSameAs(taskDto);
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getMilestoneId()).isEqualTo(MILESTONE_ID);
    }

    @Test
    void should_clear_project_and_milestone_when_both_are_missing() {
        Task task = new Task();
        task.setProjectId(PROJECT_ID);
        task.setMilestoneId(MILESTONE_ID);
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrieveEntity(TASK_ID)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, null, null);

        assertThat(task.getProjectId()).isNull();
        assertThat(task.getMilestoneId()).isNull();
    }

    @Test
    void should_throw_exception_when_project_is_given_without_milestone() {
        assertThatThrownBy(() -> taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, PROJECT_ID, " "))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskRetrieveService, taskRepository);
    }

    @Test
    void should_throw_exception_when_milestone_is_given_without_project() {
        assertThatThrownBy(() -> taskUpdateService.updateTaskProjectAndMilestone(TASK_ID, null, MILESTONE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskRetrieveService, taskRepository);
    }

    @Test
    void should_detach_all_tasks_from_milestone_and_its_project() {
        taskUpdateService.updateAllMilestoneIdsAndProjectIdsAsNullWithMilestoneId(MILESTONE_ID);

        verify(taskRepository).updateAllMilestoneIdsAndProjectIdsAsNullWithMilestoneId(MILESTONE_ID);
    }

    private TaskDescriptionUpdateVo buildDescriptionUpdateVo() {
        TaskDescriptionUpdateVo taskDescriptionUpdateVo = new TaskDescriptionUpdateVo();
        taskDescriptionUpdateVo.setTaskId(TASK_ID);
        taskDescriptionUpdateVo.setDescription(DESCRIPTION);
        return taskDescriptionUpdateVo;
    }

    private TeamWorkflowStatusDto buildStatus(String name, TeamWorkflowStateGroup teamWorkflowStateGroup) {
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        teamWorkflowStatusDto.setName(name);
        teamWorkflowStatusDto.setWorkflowStateGroup(teamWorkflowStateGroup);
        return teamWorkflowStatusDto;
    }
}

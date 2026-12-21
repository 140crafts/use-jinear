package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskSubscriptionConverter;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.richtext.InitializeRichTextVo;
import co.jinear.core.model.vo.task.InitializeTaskBoardEntryVo;
import co.jinear.core.model.vo.task.InitializeTaskFeedItemVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import co.jinear.core.model.vo.task.TaskSubscriptionInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.repository.TaskRepository;
import co.jinear.core.service.richtext.RichTextInitializeService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryOperationService;
import co.jinear.core.service.task.collaborator.TaskCollaboratorService;
import co.jinear.core.service.task.customfield.TaskCustomFieldValueOperationService;
import co.jinear.core.service.task.feed.TaskFeedItemOperationService;
import co.jinear.core.service.task.relation.TaskRelationInitializeService;
import co.jinear.core.service.task.subscription.TaskSubscriptionOperationService;
import co.jinear.core.service.team.TeamLockService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicSequenceService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskInitializeServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String OWNER_ID = "account-owner";
    private static final String OWNER_SESSION_ID = "session-owner";
    private static final String ASSIGNEE_ID = "account-assignee";
    private static final String COLLABORATOR_ID = "account-collaborator";
    private static final String TITLE = "Write release notes";
    private static final String DESCRIPTION = "<p>All changes since the last release</p>";
    private static final String PARENT_TASK_ID = "task-parent";
    private static final String BOARD_ID = "board-1";
    private static final String FEED_ID = "feed-1";
    private static final String FEED_ITEM_ID = "feed-item-1";
    private static final String PROJECT_ID = "project-1";
    private static final String MILESTONE_ID = "milestone-1";
    private static final String BACKLOG_STATUS_ID = "status-backlog";
    private static final Long MAX_TEAM_TAG_NO = 41L;
    private static final Integer NEXT_TOPIC_TAG_NO = 7;
    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2026-12-08T09:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-10T17:00:00Z");

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskLockService taskLockService;
    @Mock
    private TeamLockService teamLockService;
    @Mock
    private TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;
    @Mock
    private TopicSequenceService topicSequenceService;
    @Mock
    private RichTextInitializeService richTextInitializeService;
    @Mock
    private TaskRelationInitializeService taskRelationInitializeService;
    @Mock
    private TaskSubscriptionConverter taskSubscriptionConverter;
    @Mock
    private TaskSubscriptionOperationService taskSubscriptionOperationService;
    @Mock
    private TaskBoardEntryOperationService taskBoardEntryOperationService;
    @Mock
    private TaskFeedItemOperationService taskFeedItemOperationService;
    @Mock
    private TaskAnalyticsService taskAnalyticsService;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private TaskCollaboratorService taskCollaboratorService;
    @Mock
    private TaskCustomFieldValueOperationService taskCustomFieldValueOperationService;
    @Mock
    private EntityManager entityManager;
    @Captor
    private ArgumentCaptor<Task> taskCaptor;
    @Captor
    private ArgumentCaptor<InitializeRichTextVo> initializeRichTextVoCaptor;
    @Captor
    private ArgumentCaptor<TaskRelationInitializeVo> taskRelationInitializeVoCaptor;
    @Captor
    private ArgumentCaptor<InitializeTaskBoardEntryVo> initializeTaskBoardEntryVoCaptor;
    @Captor
    private ArgumentCaptor<InitializeTaskFeedItemVo> initializeTaskFeedItemVoCaptor;

    private TaskInitializeService taskInitializeService;

    @BeforeEach
    void setUp() {
        taskInitializeService = new TaskInitializeService(
                taskRepository,
                taskLockService,
                teamLockService,
                teamWorkflowStatusRetrieveService,
                topicSequenceService,
                richTextInitializeService,
                taskRelationInitializeService,
                taskSubscriptionConverter,
                taskSubscriptionOperationService,
                taskBoardEntryOperationService,
                taskFeedItemOperationService,
                taskAnalyticsService,
                taskFtsRefreshService,
                taskCollaboratorService,
                taskCustomFieldValueOperationService,
                entityManager
        );
    }

    @Test
    void should_save_task_with_next_team_tag_and_backlog_status_and_subscribe_owner() {
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        TaskSubscriptionInitializeVo ownerSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(MAX_TEAM_TAG_NO);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(this::assignTaskIdAndReturnTask);
        when(taskSubscriptionConverter.map(OWNER_ID, TASK_ID)).thenReturn(ownerSubscriptionInitializeVo);

        String taskId = taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);

        assertThat(taskId).isEqualTo(TASK_ID);
        InOrder inOrder = inOrder(teamLockService, taskAnalyticsService, teamWorkflowStatusRetrieveService, taskRepository, taskSubscriptionConverter, taskSubscriptionOperationService, taskFtsRefreshService, entityManager);
        inOrder.verify(teamLockService).lockTeamForTaskInitialization(TEAM_ID);
        inOrder.verify(taskAnalyticsService).retrieveMaxTeamTagNo(TEAM_ID);
        inOrder.verify(teamWorkflowStatusRetrieveService).retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG);
        inOrder.verify(taskRepository).saveAndFlush(taskCaptor.capture());
        inOrder.verify(taskSubscriptionConverter).map(OWNER_ID, TASK_ID);
        inOrder.verify(taskSubscriptionOperationService).initializeTaskSubscription(ownerSubscriptionInitializeVo);
        inOrder.verify(taskFtsRefreshService).markDirty();
        inOrder.verify(entityManager).flush();
        inOrder.verify(entityManager).clear();
        inOrder.verify(teamLockService).unlockTeamForTaskInitialization(TEAM_ID);
        inOrder.verifyNoMoreInteractions();
        Task savedTask = taskCaptor.getValue();
        assertThat(savedTask.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(savedTask.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(savedTask.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(savedTask.getTitle()).isEqualTo(TITLE);
        assertThat(savedTask.getTeamTagNo()).isEqualTo(42);
        assertThat(savedTask.getTopicId()).isNull();
        assertThat(savedTask.getTopicTagNo()).isNull();
        assertThat(savedTask.getWorkflowStatusId()).isEqualTo(BACKLOG_STATUS_ID);
        verifyNoInteractions(taskLockService, topicSequenceService, richTextInitializeService, taskRelationInitializeService, taskBoardEntryOperationService, taskFeedItemOperationService, taskCollaboratorService, taskCustomFieldValueOperationService);
    }

    @Test
    void should_initialize_every_optional_part_when_all_are_given() {
        TaskInitializeVo taskInitializeVo = buildFullInitializeVo();
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        TaskSubscriptionInitializeVo ownerSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        TaskSubscriptionInitializeVo assigneeSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        List<TaskCustomFieldValueVo> customFieldValues = taskInitializeVo.getCustomFieldValues();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(MAX_TEAM_TAG_NO);
        when(topicSequenceService.incrementTopicSequence(TOPIC_ID)).thenReturn(NEXT_TOPIC_TAG_NO);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(this::assignTaskIdAndReturnTask);
        when(taskSubscriptionConverter.map(OWNER_ID, TASK_ID)).thenReturn(ownerSubscriptionInitializeVo);
        when(taskSubscriptionConverter.map(ASSIGNEE_ID, TASK_ID)).thenReturn(assigneeSubscriptionInitializeVo);

        String taskId = taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);

        assertThat(taskId).isEqualTo(TASK_ID);
        InOrder inOrder = inOrder(teamLockService, taskLockService, taskRepository, richTextInitializeService, taskRelationInitializeService, taskSubscriptionOperationService, taskBoardEntryOperationService, taskFeedItemOperationService, taskCollaboratorService, taskCustomFieldValueOperationService, taskFtsRefreshService, entityManager);
        inOrder.verify(teamLockService).lockTeamForTaskInitialization(TEAM_ID);
        inOrder.verify(taskLockService).lockTopicForTaskInitialization(TOPIC_ID);
        inOrder.verify(taskRepository).saveAndFlush(taskCaptor.capture());
        inOrder.verify(richTextInitializeService).initializeRichText(initializeRichTextVoCaptor.capture());
        inOrder.verify(taskRelationInitializeService).initializeTaskRelation(taskRelationInitializeVoCaptor.capture());
        inOrder.verify(taskSubscriptionOperationService).initializeTaskSubscription(ownerSubscriptionInitializeVo);
        inOrder.verify(taskSubscriptionOperationService).initializeTaskSubscription(assigneeSubscriptionInitializeVo);
        inOrder.verify(taskBoardEntryOperationService).initialize(initializeTaskBoardEntryVoCaptor.capture());
        inOrder.verify(taskFeedItemOperationService).initializeTaskFeedItemRelation(initializeTaskFeedItemVoCaptor.capture());
        inOrder.verify(taskCollaboratorService).upsertTaskCollaborators(TASK_ID, List.of(COLLABORATOR_ID));
        inOrder.verify(taskCustomFieldValueOperationService).initializeValuesOfNewTask(TASK_ID, customFieldValues);
        inOrder.verify(taskFtsRefreshService).markDirty();
        inOrder.verify(entityManager).flush();
        inOrder.verify(entityManager).clear();
        inOrder.verify(teamLockService).unlockTeamForTaskInitialization(TEAM_ID);
        inOrder.verify(taskLockService).unlockTopicForTaskInitialization(TOPIC_ID);
        inOrder.verifyNoMoreInteractions();
        Task savedTask = taskCaptor.getValue();
        assertThat(savedTask.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(savedTask.getTopicTagNo()).isEqualTo(NEXT_TOPIC_TAG_NO);
        assertThat(savedTask.getTeamTagNo()).isEqualTo(42);
        assertThat(savedTask.getAssignedTo()).isEqualTo(ASSIGNEE_ID);
        assertThat(savedTask.getAssignedDate()).isEqualTo(ASSIGNED_DATE);
        assertThat(savedTask.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(savedTask.getHasPreciseAssignedDate()).isTrue();
        assertThat(savedTask.getHasPreciseDueDate()).isFalse();
        assertThat(savedTask.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(savedTask.getMilestoneId()).isEqualTo(MILESTONE_ID);
        InitializeRichTextVo initializeRichTextVo = initializeRichTextVoCaptor.getValue();
        assertThat(initializeRichTextVo.getRelatedObjectId()).isEqualTo(TASK_ID);
        assertThat(initializeRichTextVo.getValue()).isEqualTo(DESCRIPTION);
        assertThat(initializeRichTextVo.getType()).isEqualTo(RichTextType.TASK_DETAIL);
        TaskRelationInitializeVo taskRelationInitializeVo = taskRelationInitializeVoCaptor.getValue();
        assertThat(taskRelationInitializeVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskRelationInitializeVo.getRelatedTaskId()).isEqualTo(PARENT_TASK_ID);
        assertThat(taskRelationInitializeVo.getRelation()).isEqualTo(TaskRelationType.SUBTASK);
        assertThat(taskRelationInitializeVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskRelationInitializeVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(taskRelationInitializeVo.getPerformedBy()).isEqualTo(OWNER_ID);
        assertThat(taskRelationInitializeVo.getPerformedBySessionId()).isEqualTo(OWNER_SESSION_ID);
        InitializeTaskBoardEntryVo initializeTaskBoardEntryVo = initializeTaskBoardEntryVoCaptor.getValue();
        assertThat(initializeTaskBoardEntryVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(initializeTaskBoardEntryVo.getTaskBoardId()).isEqualTo(BOARD_ID);
        InitializeTaskFeedItemVo initializeTaskFeedItemVo = initializeTaskFeedItemVoCaptor.getValue();
        assertThat(initializeTaskFeedItemVo.getTaskId()).isEqualTo(TASK_ID);
        assertThat(initializeTaskFeedItemVo.getFeedId()).isEqualTo(FEED_ID);
        assertThat(initializeTaskFeedItemVo.getFeedItemId()).isEqualTo(FEED_ITEM_ID);
    }

    @Test
    void should_subscribe_only_owner_when_owner_assigns_task_to_self() {
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        taskInitializeVo.setAssignedTo(OWNER_ID);
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        TaskSubscriptionInitializeVo ownerSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(MAX_TEAM_TAG_NO);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(this::assignTaskIdAndReturnTask);
        when(taskSubscriptionConverter.map(OWNER_ID, TASK_ID)).thenReturn(ownerSubscriptionInitializeVo);

        taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);

        verify(taskSubscriptionOperationService).initializeTaskSubscription(ownerSubscriptionInitializeVo);
        verify(taskSubscriptionConverter, never()).map(ASSIGNEE_ID, TASK_ID);
    }

    @Test
    void should_skip_feed_item_when_feed_item_id_is_missing() {
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        taskInitializeVo.setFeedId(FEED_ID);
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        TaskSubscriptionInitializeVo ownerSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(MAX_TEAM_TAG_NO);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(this::assignTaskIdAndReturnTask);
        when(taskSubscriptionConverter.map(OWNER_ID, TASK_ID)).thenReturn(ownerSubscriptionInitializeVo);

        taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);

        verifyNoInteractions(taskFeedItemOperationService);
    }

    @Test
    void should_skip_collaborators_and_custom_field_values_when_lists_are_empty() {
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        taskInitializeVo.setCollaboratorIds(List.of());
        taskInitializeVo.setCustomFieldValues(List.of());
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        TaskSubscriptionInitializeVo ownerSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(MAX_TEAM_TAG_NO);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(this::assignTaskIdAndReturnTask);
        when(taskSubscriptionConverter.map(OWNER_ID, TASK_ID)).thenReturn(ownerSubscriptionInitializeVo);

        taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);

        verifyNoInteractions(taskCollaboratorService, taskCustomFieldValueOperationService);
    }

    @Test
    void should_give_first_team_tag_number_when_team_has_no_task() {
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        TaskSubscriptionInitializeVo ownerSubscriptionInitializeVo = new TaskSubscriptionInitializeVo();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(0L);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenAnswer(this::assignTaskIdAndReturnTask);
        when(taskSubscriptionConverter.map(OWNER_ID, TASK_ID)).thenReturn(ownerSubscriptionInitializeVo);

        taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);

        verify(taskRepository).saveAndFlush(taskCaptor.capture());
        Task savedTask = taskCaptor.getValue();
        assertThat(savedTask.getTeamTagNo()).isEqualTo(1);
    }

    @Test
    void should_release_team_and_topic_locks_when_save_fails() {
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        taskInitializeVo.setTopicId(TOPIC_ID);
        TeamWorkflowStatusDto backlogStatus = buildBacklogStatus();
        when(taskAnalyticsService.retrieveMaxTeamTagNo(TEAM_ID)).thenReturn(MAX_TEAM_TAG_NO);
        when(topicSequenceService.incrementTopicSequence(TOPIC_ID)).thenReturn(NEXT_TOPIC_TAG_NO);
        when(teamWorkflowStatusRetrieveService.retrieveFirstFromGroup(TEAM_ID, TeamWorkflowStateGroup.BACKLOG)).thenReturn(backlogStatus);
        when(taskRepository.saveAndFlush(any(Task.class))).thenThrow(new DataIntegrityViolationException("duplicate team tag"));

        assertThatThrownBy(() -> taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo))
                .isInstanceOf(DataIntegrityViolationException.class);

        verify(teamLockService).unlockTeamForTaskInitialization(TEAM_ID);
        verify(taskLockService).unlockTopicForTaskInitialization(TOPIC_ID);
        verifyNoInteractions(taskSubscriptionOperationService, taskFtsRefreshService);
    }

    private Task assignTaskIdAndReturnTask(InvocationOnMock invocation) {
        Task task = invocation.getArgument(0);
        task.setTaskId(TASK_ID);
        return task;
    }

    private TeamWorkflowStatusDto buildBacklogStatus() {
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        teamWorkflowStatusDto.setTeamWorkflowStatusId(BACKLOG_STATUS_ID);
        return teamWorkflowStatusDto;
    }

    private TaskInitializeVo buildMinimalInitializeVo() {
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        taskInitializeVo.setWorkspaceId(WORKSPACE_ID);
        taskInitializeVo.setTeamId(TEAM_ID);
        taskInitializeVo.setOwnerId(OWNER_ID);
        taskInitializeVo.setOwnerSessionId(OWNER_SESSION_ID);
        taskInitializeVo.setTitle(TITLE);
        return taskInitializeVo;
    }

    private TaskInitializeVo buildFullInitializeVo() {
        TaskCustomFieldValueVo taskCustomFieldValueVo = new TaskCustomFieldValueVo();
        taskCustomFieldValueVo.setTaskCustomFieldId("custom-field-1");
        TaskInitializeVo taskInitializeVo = buildMinimalInitializeVo();
        taskInitializeVo.setTopicId(TOPIC_ID);
        taskInitializeVo.setAssignedTo(ASSIGNEE_ID);
        taskInitializeVo.setAssignedDate(ASSIGNED_DATE);
        taskInitializeVo.setDueDate(DUE_DATE);
        taskInitializeVo.setHasPreciseAssignedDate(true);
        taskInitializeVo.setHasPreciseDueDate(false);
        taskInitializeVo.setDescription(DESCRIPTION);
        taskInitializeVo.setSubTaskOf(PARENT_TASK_ID);
        taskInitializeVo.setBoardId(BOARD_ID);
        taskInitializeVo.setFeedId(FEED_ID);
        taskInitializeVo.setFeedItemId(FEED_ITEM_ID);
        taskInitializeVo.setProjectId(PROJECT_ID);
        taskInitializeVo.setMilestoneId(MILESTONE_ID);
        taskInitializeVo.setCollaboratorIds(List.of(COLLABORATOR_ID));
        taskInitializeVo.setCustomFieldValues(List.of(taskCustomFieldValueVo));
        return taskInitializeVo;
    }
}

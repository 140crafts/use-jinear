package co.jinear.core.service.workspace.activity;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.converter.workspace.WorkspaceActivityConverter;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.project.MilestoneDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.project.MilestoneRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.service.task.checklist.ChecklistItemService;
import co.jinear.core.service.task.checklist.ChecklistRetrieveService;
import co.jinear.core.service.task.media.TaskMediaRetrieveService;
import co.jinear.core.service.task.relation.TaskRelationRetrieveService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceActivityDetailRetrieveServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TASK_ID = "task-1";
    private static final String OLD_STATE = "old-1";
    private static final String NEW_STATE = "new-1";
    private static final String RELATED_OBJECT_ID = "related-1";

    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private TaskRelationRetrieveService taskRelationRetrieveService;
    @Mock
    private WorkspaceActivityConverter workspaceActivityConverter;
    @Mock
    private ChecklistRetrieveService checklistRetrieveService;
    @Mock
    private ChecklistItemService checklistItemService;
    @Mock
    private TaskTagConverter taskTagConverter;
    @Mock
    private TaskMediaRetrieveService taskMediaRetrieveService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private FeProperties feProperties;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private MilestoneRetrieveService milestoneRetrieveService;

    private WorkspaceActivityDetailRetrieveService workspaceActivityDetailRetrieveService;

    private WorkspaceActivity workspaceActivity;

    @BeforeEach
    void setUp() {
        workspaceActivity = new WorkspaceActivity();
        workspaceActivityDetailRetrieveService = new WorkspaceActivityDetailRetrieveService(
                richTextRetrieveService,
                teamWorkflowStatusRetrieveService,
                topicRetrieveService,
                accountRetrieveService,
                taskRelationRetrieveService,
                workspaceActivityConverter,
                checklistRetrieveService,
                checklistItemService,
                taskTagConverter,
                taskMediaRetrieveService,
                workspaceRetrieveService,
                teamRetrieveService,
                feProperties,
                projectRetrieveService,
                milestoneRetrieveService
        );
    }

    @Test
    void should_attach_workspace_and_team_without_group_for_team_activity() {
        WorkspaceActivityDto workspaceActivityDto = stubConvertedActivity(WorkspaceActivityType.MEMBER_JOIN);
        workspaceActivityDto.setWorkspaceId(WORKSPACE_ID);
        workspaceActivityDto.setTeamId(TEAM_ID);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        TeamDto teamDto = new TeamDto();
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getWorkspaceDto()).isSameAs(workspaceDto);
        assertThat(result.getTeamDto()).isSameAs(teamDto);
        assertThat(result.getGroupId()).isNull();
        assertThat(result.getGroupTitle()).isNull();
        assertThat(result.getGroupLink()).isNull();
        verifyNoInteractions(richTextRetrieveService, teamWorkflowStatusRetrieveService, topicRetrieveService, accountRetrieveService, taskTagConverter);
    }

    @Test
    void should_skip_workspace_and_team_lookup_when_ids_are_missing() {
        stubConvertedActivity(WorkspaceActivityType.MEMBER_JOIN);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getWorkspaceDto()).isNull();
        assertThat(result.getTeamDto()).isNull();
        verifyNoInteractions(workspaceRetrieveService, teamRetrieveService);
    }

    @Test
    void should_attach_old_and_new_descriptions_for_description_edit() {
        stubConvertedActivity(WorkspaceActivityType.EDIT_TASK_DESC);
        RichTextDto oldDescription = new RichTextDto();
        RichTextDto newDescription = new RichTextDto();
        when(richTextRetrieveService.retrieveIncludingPassivesOptional(OLD_STATE)).thenReturn(Optional.of(oldDescription));
        when(richTextRetrieveService.retrieveIncludingPassivesOptional(NEW_STATE)).thenReturn(Optional.of(newDescription));

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldDescription()).isSameAs(oldDescription);
        assertThat(result.getNewDescription()).isSameAs(newDescription);
    }

    @Test
    void should_attach_old_and_new_workflow_statuses_for_status_change() {
        stubConvertedActivity(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS);
        TeamWorkflowStatusDto newStatus = new TeamWorkflowStatusDto();
        when(teamWorkflowStatusRetrieveService.retrieveOptional(OLD_STATE)).thenReturn(Optional.empty());
        when(teamWorkflowStatusRetrieveService.retrieveOptional(NEW_STATE)).thenReturn(Optional.of(newStatus));

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldWorkflowStatusDto()).isNull();
        assertThat(result.getNewWorkflowStatusDto()).isSameAs(newStatus);
    }

    @Test
    void should_attach_old_and_new_topics_for_topic_change() {
        stubConvertedActivity(WorkspaceActivityType.TASK_UPDATE_TOPIC);
        TopicDto oldTopic = new TopicDto();
        TopicDto newTopic = new TopicDto();
        when(topicRetrieveService.retrieveOptional(OLD_STATE)).thenReturn(Optional.of(oldTopic));
        when(topicRetrieveService.retrieveOptional(NEW_STATE)).thenReturn(Optional.of(newTopic));

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldTopicDto()).isSameAs(oldTopic);
        assertThat(result.getNewTopicDto()).isSameAs(newTopic);
    }

    @Test
    void should_attach_new_assignee_and_skip_missing_old_assignee() {
        WorkspaceActivityDto workspaceActivityDto = stubConvertedActivity(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE);
        workspaceActivityDto.setOldState(null);
        PlainAccountProfileDto newAssignee = new PlainAccountProfileDto();
        when(accountRetrieveService.retrievePlainAccountProfile(NEW_STATE)).thenReturn(newAssignee);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldAssignedToAccount()).isNull();
        assertThat(result.getNewAssignedToAccount()).isSameAs(newAssignee);
    }

    @Test
    void should_attach_new_relation_for_relation_initialized() {
        stubConvertedActivity(WorkspaceActivityType.RELATION_INITIALIZED);
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        when(taskRelationRetrieveService.retrieveTaskRelationInclPassive(RELATED_OBJECT_ID)).thenReturn(taskRelationDto);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getNewTaskRelationDto()).isSameAs(taskRelationDto);
        assertThat(result.getOldTaskRelationDto()).isNull();
    }

    @Test
    void should_attach_old_relation_for_relation_removed() {
        stubConvertedActivity(WorkspaceActivityType.RELATION_REMOVED);
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        when(taskRelationRetrieveService.retrieveTaskRelationInclPassive(RELATED_OBJECT_ID)).thenReturn(taskRelationDto);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldTaskRelationDto()).isSameAs(taskRelationDto);
        assertThat(result.getNewTaskRelationDto()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceActivityType.class, names = {"CHECKLIST_INITIALIZED", "CHECKLIST_REMOVED", "CHECKLIST_TITLE_CHANGED"})
    void should_attach_checklist_for_checklist_activity(WorkspaceActivityType type) {
        stubConvertedActivity(type);
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRetrieveService.retrieveIncludingPassive(RELATED_OBJECT_ID)).thenReturn(checklistDto);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getRelatedChecklist()).isSameAs(checklistDto);
        verifyNoInteractions(checklistItemService);
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceActivityType.class, names = {"CHECKLIST_ITEM_CHECKED_STATUS_CHANGED", "CHECKLIST_ITEM_LABEL_CHANGED", "CHECKLIST_ITEM_REMOVED", "CHECKLIST_ITEM_INITIALIZED"})
    void should_attach_checklist_item_for_checklist_item_activity(WorkspaceActivityType type) {
        stubConvertedActivity(type);
        ChecklistItemDto checklistItemDto = new ChecklistItemDto();
        when(checklistItemService.retrieveIncludingPassive(RELATED_OBJECT_ID)).thenReturn(checklistItemDto);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getRelatedChecklistItem()).isSameAs(checklistItemDto);
        verifyNoInteractions(checklistRetrieveService);
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceActivityType.class, names = {"ATTACHMENT_ADDED", "ATTACHMENT_DELETED"})
    void should_attach_task_media_for_attachment_activity(WorkspaceActivityType type) {
        stubConvertedActivity(type);
        MediaDto mediaDto = new MediaDto();
        when(taskMediaRetrieveService.retrieveInclDeleted(TASK_ID, RELATED_OBJECT_ID)).thenReturn(mediaDto);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getRelatedTaskMedia()).isSameAs(mediaDto);
    }

    @Test
    void should_attach_found_projects_for_project_assignment_update() {
        stubConvertedActivity(WorkspaceActivityType.TASK_PROJECT_ASSIGNMENT_UPDATE);
        ProjectDto newProject = new ProjectDto();
        when(projectRetrieveService.retrieveOptional(OLD_STATE)).thenReturn(Optional.empty());
        when(projectRetrieveService.retrieveOptional(NEW_STATE)).thenReturn(Optional.of(newProject));

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldProject()).isNull();
        assertThat(result.getNewProject()).isSameAs(newProject);
    }

    @Test
    void should_attach_found_milestones_for_milestone_assignment_update() {
        stubConvertedActivity(WorkspaceActivityType.TASK_MILESTONE_ASSIGNMENT_UPDATE);
        MilestoneDto oldMilestone = new MilestoneDto();
        MilestoneDto newMilestone = new MilestoneDto();
        when(milestoneRetrieveService.retrieveOptional(OLD_STATE)).thenReturn(Optional.of(oldMilestone));
        when(milestoneRetrieveService.retrieveOptional(NEW_STATE)).thenReturn(Optional.of(newMilestone));

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldMilestoneDto()).isSameAs(oldMilestone);
        assertThat(result.getNewMilestoneDto()).isSameAs(newMilestone);
    }

    @Test
    void should_split_collaborator_ids_and_attach_profiles() {
        WorkspaceActivityDto workspaceActivityDto = stubConvertedActivity(WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST);
        workspaceActivityDto.setOldState("account-1");
        workspaceActivityDto.setNewState("account-1,account-2");
        List<PlainAccountProfileDto> oldCollaborators = List.of(new PlainAccountProfileDto());
        List<PlainAccountProfileDto> newCollaborators = List.of(new PlainAccountProfileDto(), new PlainAccountProfileDto());
        when(accountRetrieveService.retrieveAllPlainAccountProfiles(List.of("account-1"))).thenReturn(oldCollaborators);
        when(accountRetrieveService.retrieveAllPlainAccountProfiles(List.of("account-1", "account-2"))).thenReturn(newCollaborators);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getOldCollaborators()).isSameAs(oldCollaborators);
        assertThat(result.getNewCollaborators()).isSameAs(newCollaborators);
    }

    @Test
    void should_group_task_activity_by_task_with_tag_title_and_link() {
        WorkspaceActivityDto workspaceActivityDto = stubConvertedActivity(WorkspaceActivityType.EDIT_TASK_TITLE);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("jinear-it");
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setTitle("Fix login");
        taskDto.setWorkspace(workspaceDto);
        workspaceActivityDto.setRelatedTask(taskDto);
        when(taskTagConverter.retrieveTaskTag(taskDto)).thenReturn("JIT-7");
        when(feProperties.getTaskUrl()).thenReturn("https://app.jinear.test/{workspaceName}/task/{taskTag}");

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getGroupId()).isEqualTo(TASK_ID);
        assertThat(result.getGroupTitle()).isEqualTo("[JIT-7] Fix login");
        assertThat(result.getGroupLink()).isEqualTo("https://app.jinear.test/jinear-it/task/JIT-7");
    }

    @Test
    void should_give_empty_group_title_when_task_activity_has_no_related_task() {
        stubConvertedActivity(WorkspaceActivityType.TASK_INITIALIZED);

        WorkspaceActivityDto result = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);

        assertThat(result.getGroupId()).isNull();
        assertThat(result.getGroupTitle()).isEqualTo("[] ");
        assertThat(result.getGroupLink()).isNull();
        verifyNoInteractions(taskTagConverter, feProperties);
    }

    private WorkspaceActivityDto stubConvertedActivity(WorkspaceActivityType type) {
        WorkspaceActivityDto workspaceActivityDto = new WorkspaceActivityDto();
        workspaceActivityDto.setType(type);
        workspaceActivityDto.setTaskId(TASK_ID);
        workspaceActivityDto.setOldState(OLD_STATE);
        workspaceActivityDto.setNewState(NEW_STATE);
        workspaceActivityDto.setRelatedObjectId(RELATED_OBJECT_ID);
        when(workspaceActivityConverter.map(workspaceActivity)).thenReturn(workspaceActivityDto);
        return workspaceActivityDto;
    }
}

package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverter;
import co.jinear.core.converter.team.TeamDtoConverter;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.account.AccountProfileMedia;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.entity.project.Milestone;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.model.entity.task.TaskCollaborator;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.entity.topic.Topic;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskDtoConverterTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String RELATED_TASK_ID = "task-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2026-12-08T09:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-10T17:00:00Z");

    @Mock
    private TeamDtoConverter teamDtoConverter;
    @Mock
    private AccessibleMediaDtoConverter accessibleMediaDtoConverter;
    @Mock
    private ProjectDtoConverter projectDtoConverter;
    @Mock
    private PlainTaskBoardEntryDtoConverter plainTaskBoardEntryDtoConverter;
    @Mock
    private TaskCollaboratorDtoConverter taskCollaboratorDtoConverter;
    @Mock
    private TaskCustomFieldValueDtoConverter taskCustomFieldValueDtoConverter;
    @Mock
    private TaskUrlConverter taskUrlConverter;

    private TaskDtoConverter taskDtoConverter;

    @BeforeEach
    void setUp() {
        taskDtoConverter = new TaskDtoConverterImpl(
                teamDtoConverter,
                accessibleMediaDtoConverter,
                projectDtoConverter,
                plainTaskBoardEntryDtoConverter,
                taskCollaboratorDtoConverter,
                taskCustomFieldValueDtoConverter,
                taskUrlConverter
        );
    }

    @Test
    void should_map_task_dto_and_reminders_passive_id_to_workflow_update() {
        TaskDto taskDto = new TaskDto();

        UpdateTaskWorkflowDto updateTaskWorkflowDto = taskDtoConverter.map(taskDto, "passive-reminders");

        assertThat(updateTaskWorkflowDto.getTaskDto()).isSameAs(taskDto);
        assertThat(updateTaskWorkflowDto.getRemindersPassiveId()).isEqualTo("passive-reminders");
    }

    @Test
    void should_map_task() {
        Media ownerMedia = new Media();
        Media assigneeMedia = new Media();
        Account owner = buildAccount("account-owner", "owner", ownerMedia);
        Account assignee = buildAccount("account-member", "member", assigneeMedia);
        Workspace workspace = buildWorkspace();
        Team team = buildTeam(workspace);
        Topic topic = new Topic();
        topic.setTopicId("topic-1");
        topic.setName("Api");
        topic.setTag("API");
        TeamWorkflowStatus workflowStatus = new TeamWorkflowStatus();
        workflowStatus.setTeamWorkflowStatusId("status-started");
        workflowStatus.setName("Started");
        workflowStatus.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        Project project = new Project();
        Milestone milestone = new Milestone();
        milestone.setMilestoneId("milestone-1");
        milestone.setTitle("Beta");
        TaskCollaborator taskCollaborator = new TaskCollaborator();
        TaskBoardEntry taskBoardEntry = new TaskBoardEntry();
        TaskCustomFieldValue taskCustomFieldValue = new TaskCustomFieldValue();
        Set<TaskCustomFieldValue> activeCustomFieldValues = Set.of(taskCustomFieldValue);
        Team relatedTeam = new Team();
        Task relatedTask = new Task();
        relatedTask.setTaskId(RELATED_TASK_ID);
        relatedTask.setTitle("Parent task");
        relatedTask.setTeam(relatedTeam);
        TaskRelation taskRelation = new TaskRelation();
        taskRelation.setTaskRelationId("relation-1");
        taskRelation.setTaskId(TASK_ID);
        taskRelation.setRelatedTaskId(RELATED_TASK_ID);
        taskRelation.setRelationType(TaskRelationType.SUBTASK);
        taskRelation.setRelatedTask(relatedTask);
        Task task = buildTask();
        task.setOwner(owner);
        task.setAssignedToAccount(assignee);
        task.setWorkspace(workspace);
        task.setTeam(team);
        task.setTopic(topic);
        task.setWorkflowStatus(workflowStatus);
        task.setProject(project);
        task.setMilestone(milestone);
        task.setRelations(Set.of(taskRelation));
        task.setTaskCollaborators(Set.of(taskCollaborator));
        task.setTaskBoardEntries(Set.of(taskBoardEntry));
        task.setActiveCustomFieldValues(activeCustomFieldValues);
        AccessibleMediaDto ownerPicture = new AccessibleMediaDto();
        AccessibleMediaDto assigneePicture = new AccessibleMediaDto();
        ProjectDto projectDto = new ProjectDto();
        TaskCollaboratorDto taskCollaboratorDto = new TaskCollaboratorDto();
        PlainTaskBoardEntryDto plainTaskBoardEntryDto = new PlainTaskBoardEntryDto();
        TaskCustomFieldWithValuesDto taskCustomFieldWithValuesDto = new TaskCustomFieldWithValuesDto();
        TeamDto relatedTeamDto = new TeamDto();
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(ownerMedia)).thenReturn(ownerPicture);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(assigneeMedia)).thenReturn(assigneePicture);
        when(projectDtoConverter.convert(project)).thenReturn(projectDto);
        when(taskCollaboratorDtoConverter.convert(taskCollaborator)).thenReturn(taskCollaboratorDto);
        when(plainTaskBoardEntryDtoConverter.mapPlain(taskBoardEntry)).thenReturn(plainTaskBoardEntryDto);
        when(taskCustomFieldValueDtoConverter.groupActiveValuesByFieldInDisplayOrder(activeCustomFieldValues)).thenReturn(List.of(taskCustomFieldWithValuesDto));
        when(teamDtoConverter.map(relatedTeam)).thenReturn(relatedTeamDto);

        TaskDto taskDto = taskDtoConverter.map(task);

        assertThat(taskDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskDto.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(taskDto.getTopicId()).isEqualTo("topic-1");
        assertThat(taskDto.getOwnerId()).isEqualTo("account-owner");
        assertThat(taskDto.getAssignedTo()).isEqualTo("account-member");
        assertThat(taskDto.getWorkflowStatusId()).isEqualTo("status-started");
        assertThat(taskDto.getAssignedDate()).isEqualTo(ASSIGNED_DATE);
        assertThat(taskDto.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(taskDto.getHasPreciseAssignedDate()).isTrue();
        assertThat(taskDto.getHasPreciseDueDate()).isFalse();
        assertThat(taskDto.getTeamTagNo()).isEqualTo(12);
        assertThat(taskDto.getTopicTagNo()).isEqualTo(3);
        assertThat(taskDto.getTitle()).isEqualTo("Write release notes");
        assertThat(taskDto.getProjectId()).isEqualTo("project-1");
        assertThat(taskDto.getMilestoneId()).isEqualTo("milestone-1");
        assertThat(taskDto.getOwner().getAccountId()).isEqualTo("account-owner");
        assertThat(taskDto.getOwner().getUsername()).isEqualTo("owner");
        assertThat(taskDto.getOwner().getProfilePicture()).isSameAs(ownerPicture);
        assertThat(taskDto.getAssignedToAccount().getUsername()).isEqualTo("member");
        assertThat(taskDto.getAssignedToAccount().getProfilePicture()).isSameAs(assigneePicture);
        assertThat(taskDto.getWorkspace().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskDto.getWorkspace().getUsername()).isEqualTo("jinear-it");
        assertThat(taskDto.getTeam().getTeamId()).isEqualTo(TEAM_ID);
        assertThat(taskDto.getTeam().getWorkspaceUsername()).isEqualTo("jinear-it");
        assertThat(taskDto.getTeam().getTag()).isEqualTo("jit");
        assertThat(taskDto.getTeam().getTaskVisibility()).isEqualTo(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        assertThat(taskDto.getTopic().getTag()).isEqualTo("API");
        assertThat(taskDto.getWorkflowStatus().getName()).isEqualTo("Started");
        assertThat(taskDto.getWorkflowStatus().getWorkflowStateGroup()).isEqualTo(TeamWorkflowStateGroup.STARTED);
        assertThat(taskDto.getProject()).isSameAs(projectDto);
        assertThat(taskDto.getMilestone().getTitle()).isEqualTo("Beta");
        assertThat(taskDto.getTaskCollaborators()).containsExactly(taskCollaboratorDto);
        assertThat(taskDto.getTaskBoardEntries()).containsExactly(plainTaskBoardEntryDto);
        assertThat(taskDto.getCustomFieldsWithValues()).containsExactly(taskCustomFieldWithValuesDto);
        assertThat(taskDto.getRelatedIn()).isNull();
        assertThat(taskDto.getRelations()).singleElement().satisfies(this::assertRelationToParentTask);
        assertThat(taskDto.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).extracting(RelatedTaskDto::getTeam).isSameAs(relatedTeamDto);
        verify(taskUrlConverter).fillUrl(taskDto);
    }

    @Test
    void should_map_relation() {
        Media taskOwnerMedia = new Media();
        Media taskAssigneeMedia = new Media();
        Task task = buildTask();
        task.setOwner(buildAccount("account-owner", "owner", taskOwnerMedia));
        task.setAssignedToAccount(buildAccount("account-member", "member", taskAssigneeMedia));
        Task relatedTask = new Task();
        relatedTask.setTaskId(RELATED_TASK_ID);
        relatedTask.setTitle("Parent task");
        relatedTask.setOwner(buildAccountWithoutProfilePicture("account-parent-owner", "parent-owner"));
        TaskRelation taskRelation = new TaskRelation();
        taskRelation.setTaskRelationId("relation-1");
        taskRelation.setTaskId(TASK_ID);
        taskRelation.setRelatedTaskId(RELATED_TASK_ID);
        taskRelation.setRelationType(TaskRelationType.SUBTASK);
        taskRelation.setTask(task);
        taskRelation.setRelatedTask(relatedTask);

        AccessibleMediaDto taskOwnerPicture = new AccessibleMediaDto();
        AccessibleMediaDto taskAssigneePicture = new AccessibleMediaDto();
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(taskOwnerMedia)).thenReturn(taskOwnerPicture);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(taskAssigneeMedia)).thenReturn(taskAssigneePicture);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(null)).thenReturn(null);

        TaskRelationDto taskRelationDto = taskDtoConverter.map(taskRelation);

        assertRelationToParentTask(taskRelationDto);
        assertThat(taskRelationDto.getTask().getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskRelationDto.getTask().getTitle()).isEqualTo("Write release notes");
        assertThat(taskRelationDto.getTask().getTeamTagNo()).isEqualTo(12);
        assertThat(taskRelationDto.getTask().getOwner().getUsername()).isEqualTo("owner");
        assertThat(taskRelationDto.getTask().getOwner().getProfilePicture()).isSameAs(taskOwnerPicture);
        assertThat(taskRelationDto.getTask().getAssignedToAccount().getUsername()).isEqualTo("member");
        assertThat(taskRelationDto.getTask().getAssignedToAccount().getProfilePicture()).isSameAs(taskAssigneePicture);
        assertThat(taskRelationDto.getRelatedTask().getOwner().getUsername()).isEqualTo("parent-owner");
        assertThat(taskRelationDto.getRelatedTask().getOwner().getProfilePicture()).isNull();
        assertThat(taskRelationDto.getRelatedTask().getAssignedToAccount()).isNull();
        verify(taskUrlConverter).fillUrl(taskRelationDto.getTask());
        verify(taskUrlConverter).fillUrl(taskRelationDto.getRelatedTask());
    }

    private void assertRelationToParentTask(TaskRelationDto taskRelationDto) {
        assertThat(taskRelationDto.getTaskRelationId()).isEqualTo("relation-1");
        assertThat(taskRelationDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(taskRelationDto.getRelatedTaskId()).isEqualTo(RELATED_TASK_ID);
        assertThat(taskRelationDto.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
        assertThat(taskRelationDto.getRelatedTask().getTaskId()).isEqualTo(RELATED_TASK_ID);
        assertThat(taskRelationDto.getRelatedTask().getTitle()).isEqualTo("Parent task");
    }

    private Task buildTask() {
        Task task = new Task();
        task.setTaskId(TASK_ID);
        task.setWorkspaceId(WORKSPACE_ID);
        task.setTeamId(TEAM_ID);
        task.setTopicId("topic-1");
        task.setOwnerId("account-owner");
        task.setAssignedTo("account-member");
        task.setWorkflowStatusId("status-started");
        task.setAssignedDate(ASSIGNED_DATE);
        task.setDueDate(DUE_DATE);
        task.setHasPreciseAssignedDate(true);
        task.setHasPreciseDueDate(false);
        task.setTeamTagNo(12);
        task.setTopicTagNo(3);
        task.setTitle("Write release notes");
        task.setProjectId("project-1");
        task.setMilestoneId("milestone-1");
        return task;
    }

    private Account buildAccount(String accountId, String username, Media media) {
        Username accountUsername = new Username();
        accountUsername.setUsername(username);
        AccountProfileMedia accountProfileMedia = new AccountProfileMedia();
        accountProfileMedia.setMedia(media);
        Account account = new Account();
        account.setAccountId(accountId);
        account.setUsername(accountUsername);
        account.setAccountProfileMedia(accountProfileMedia);
        return account;
    }

    private Account buildAccountWithoutProfilePicture(String accountId, String username) {
        Username accountUsername = new Username();
        accountUsername.setUsername(username);
        Account account = new Account();
        account.setAccountId(accountId);
        account.setUsername(accountUsername);
        return account;
    }

    private Workspace buildWorkspace() {
        Username workspaceUsername = new Username();
        workspaceUsername.setUsername("jinear-it");
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setUsername(workspaceUsername);
        return workspace;
    }

    private Team buildTeam(Workspace workspace) {
        Team team = new Team();
        team.setTeamId(TEAM_ID);
        team.setWorkspaceId(WORKSPACE_ID);
        team.setTag("jit");
        team.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        team.setWorkspace(workspace);
        return team;
    }
}

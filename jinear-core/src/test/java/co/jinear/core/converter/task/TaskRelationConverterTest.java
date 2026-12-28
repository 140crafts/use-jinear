package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.account.AccountProfileMedia;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskRelationConverterTest extends BaseTest {

    @Mock
    private ProjectDtoConverter projectDtoConverter;
    @Mock
    private AccessibleMediaDtoConverter accessibleMediaDtoConverter;

    private TaskRelationConverter taskRelationConverter;

    @BeforeEach
    void setUp() {
        taskRelationConverter = new TaskRelationConverterImpl(projectDtoConverter, accessibleMediaDtoConverter);
    }

    @Test
    void should_map_initialize_vo_to_entity() {
        TaskRelationInitializeVo taskRelationInitializeVo = new TaskRelationInitializeVo();
        taskRelationInitializeVo.setTaskId("task-1");
        taskRelationInitializeVo.setRelatedTaskId("task-2");
        taskRelationInitializeVo.setRelation(TaskRelationType.SUBTASK);
        taskRelationInitializeVo.setWorkspaceId("workspace-1");
        taskRelationInitializeVo.setProjectId("project-1");
        taskRelationInitializeVo.setPerformedBy("account-owner");

        TaskRelation taskRelation = taskRelationConverter.map(taskRelationInitializeVo);

        assertThat(taskRelation.getTaskRelationId()).isNull();
        assertThat(taskRelation.getTaskId()).isEqualTo("task-1");
        assertThat(taskRelation.getRelatedTaskId()).isEqualTo("task-2");
        assertThat(taskRelation.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
    }

    @Test
    void should_map_entity_to_dto_with_both_tasks() {
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        Task task = buildTask("task-1", "Subtask", project);
        Task relatedTask = buildTask("task-2", "Parent task", null);
        TaskRelation taskRelation = new TaskRelation();
        taskRelation.setTaskRelationId("relation-1");
        taskRelation.setTaskId("task-1");
        taskRelation.setRelatedTaskId("task-2");
        taskRelation.setRelationType(TaskRelationType.SUBTASK);
        taskRelation.setTask(task);
        taskRelation.setRelatedTask(relatedTask);
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        TaskRelationDto taskRelationDto = taskRelationConverter.map(taskRelation);

        assertThat(taskRelationDto.getTaskRelationId()).isEqualTo("relation-1");
        assertThat(taskRelationDto.getTaskId()).isEqualTo("task-1");
        assertThat(taskRelationDto.getRelatedTaskId()).isEqualTo("task-2");
        assertThat(taskRelationDto.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
        RelatedTaskDto taskOfRelation = taskRelationDto.getTask();
        assertThat(taskOfRelation.getTaskId()).isEqualTo("task-1");
        assertThat(taskOfRelation.getTitle()).isEqualTo("Subtask");
        assertThat(taskOfRelation.getProjectId()).isEqualTo("project-1");
        assertThat(taskOfRelation.getProjectTagNo()).isEqualTo(3);
        assertThat(taskOfRelation.getOwnerId()).isEqualTo("account-owner");
        assertThat(taskOfRelation.getOwner().getUsername()).isEqualTo("owner");
        assertThat(taskOfRelation.getWorkspace().getUsername()).isEqualTo("jinear-it");
        assertThat(taskOfRelation.getWorkflowStatus().getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.BACKLOG);
        assertThat(taskOfRelation.getProject()).isSameAs(projectDto);
        RelatedTaskDto relatedTaskOfRelation = taskRelationDto.getRelatedTask();
        assertThat(relatedTaskOfRelation.getTaskId()).isEqualTo("task-2");
        assertThat(relatedTaskOfRelation.getTitle()).isEqualTo("Parent task");
        assertThat(relatedTaskOfRelation.getProject()).isNull();
    }

    @Test
    void should_map_profile_pictures_of_owners_and_assignees_of_both_tasks() {
        Media taskAssigneeMedia = new Media();
        Media relatedTaskOwnerMedia = new Media();
        Task task = buildTask("task-1", "Subtask", null);
        task.setAssignedToAccount(buildAccount("account-member", "member", taskAssigneeMedia));
        Task relatedTask = buildTask("task-2", "Parent task", null);
        relatedTask.setOwner(buildAccount("account-parent-owner", "parent-owner", relatedTaskOwnerMedia));
        TaskRelation taskRelation = new TaskRelation();
        taskRelation.setTask(task);
        taskRelation.setRelatedTask(relatedTask);
        AccessibleMediaDto taskAssigneePicture = new AccessibleMediaDto();
        AccessibleMediaDto relatedTaskOwnerPicture = new AccessibleMediaDto();
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(taskAssigneeMedia)).thenReturn(taskAssigneePicture);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(relatedTaskOwnerMedia)).thenReturn(relatedTaskOwnerPicture);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(null)).thenReturn(null);

        TaskRelationDto taskRelationDto = taskRelationConverter.map(taskRelation);

        assertThat(taskRelationDto.getTask().getAssignedToAccount().getUsername()).isEqualTo("member");
        assertThat(taskRelationDto.getTask().getAssignedToAccount().getProfilePicture()).isSameAs(taskAssigneePicture);
        assertThat(taskRelationDto.getTask().getOwner().getUsername()).isEqualTo("owner");
        assertThat(taskRelationDto.getTask().getOwner().getProfilePicture()).isNull();
        assertThat(taskRelationDto.getRelatedTask().getOwner().getUsername()).isEqualTo("parent-owner");
        assertThat(taskRelationDto.getRelatedTask().getOwner().getProfilePicture()).isSameAs(relatedTaskOwnerPicture);
        assertThat(taskRelationDto.getRelatedTask().getAssignedToAccount()).isNull();
    }

    private Account buildAccount(String accountId, String username, Media profilePictureMedia) {
        Username accountUsername = new Username();
        accountUsername.setUsername(username);
        AccountProfileMedia accountProfileMedia = new AccountProfileMedia();
        accountProfileMedia.setMedia(profilePictureMedia);
        Account account = new Account();
        account.setAccountId(accountId);
        account.setUsername(accountUsername);
        account.setAccountProfileMedia(accountProfileMedia);
        return account;
    }

    private Task buildTask(String taskId, String title, Project project) {
        Username ownerUsername = new Username();
        ownerUsername.setUsername("owner");
        Account owner = new Account();
        owner.setAccountId("account-owner");
        owner.setUsername(ownerUsername);
        Username workspaceUsername = new Username();
        workspaceUsername.setUsername("jinear-it");
        Workspace workspace = new Workspace();
        workspace.setUsername(workspaceUsername);
        ProjectWorkflowStatus workflowStatus = new ProjectWorkflowStatus();
        workflowStatus.setWorkflowStateGroup(ProjectWorkflowStateGroup.BACKLOG);
        Task task = new Task();
        task.setTaskId(taskId);
        task.setTitle(title);
        task.setProjectId("project-1");
        task.setProjectTagNo(3);
        task.setOwnerId("account-owner");
        task.setOwner(owner);
        task.setWorkspace(workspace);
        task.setWorkflowStatus(workflowStatus);
        task.setProject(project);
        return task;
    }
}

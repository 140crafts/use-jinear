package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamDtoConverter;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskRelationConverterTest extends BaseTest {

    @Mock
    private TeamDtoConverter teamDtoConverter;

    private TaskRelationConverter taskRelationConverter;

    @BeforeEach
    void setUp() {
        taskRelationConverter = new TaskRelationConverterImpl(teamDtoConverter);
    }

    @Test
    void should_map_initialize_vo_to_entity() {
        TaskRelationInitializeVo taskRelationInitializeVo = new TaskRelationInitializeVo();
        taskRelationInitializeVo.setTaskId("task-1");
        taskRelationInitializeVo.setRelatedTaskId("task-2");
        taskRelationInitializeVo.setRelation(TaskRelationType.SUBTASK);
        taskRelationInitializeVo.setWorkspaceId("workspace-1");
        taskRelationInitializeVo.setTeamId("team-1");
        taskRelationInitializeVo.setPerformedBy("account-owner");

        TaskRelation taskRelation = taskRelationConverter.map(taskRelationInitializeVo);

        assertThat(taskRelation.getTaskRelationId()).isNull();
        assertThat(taskRelation.getTaskId()).isEqualTo("task-1");
        assertThat(taskRelation.getRelatedTaskId()).isEqualTo("task-2");
        assertThat(taskRelation.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
    }

    @Test
    void should_map_entity_to_dto_with_both_tasks() {
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        Task task = buildTask("task-1", "Subtask", team);
        Task relatedTask = buildTask("task-2", "Parent task", null);
        TaskRelation taskRelation = new TaskRelation();
        taskRelation.setTaskRelationId("relation-1");
        taskRelation.setTaskId("task-1");
        taskRelation.setRelatedTaskId("task-2");
        taskRelation.setRelationType(TaskRelationType.SUBTASK);
        taskRelation.setTask(task);
        taskRelation.setRelatedTask(relatedTask);
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        TaskRelationDto taskRelationDto = taskRelationConverter.map(taskRelation);

        assertThat(taskRelationDto.getTaskRelationId()).isEqualTo("relation-1");
        assertThat(taskRelationDto.getTaskId()).isEqualTo("task-1");
        assertThat(taskRelationDto.getRelatedTaskId()).isEqualTo("task-2");
        assertThat(taskRelationDto.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
        RelatedTaskDto taskOfRelation = taskRelationDto.getTask();
        assertThat(taskOfRelation.getTaskId()).isEqualTo("task-1");
        assertThat(taskOfRelation.getTitle()).isEqualTo("Subtask");
        assertThat(taskOfRelation.getTeamId()).isEqualTo("team-1");
        assertThat(taskOfRelation.getTeamTagNo()).isEqualTo(3);
        assertThat(taskOfRelation.getOwnerId()).isEqualTo("account-owner");
        assertThat(taskOfRelation.getOwner().getUsername()).isEqualTo("owner");
        assertThat(taskOfRelation.getWorkspace().getUsername()).isEqualTo("jinear-it");
        assertThat(taskOfRelation.getWorkflowStatus().getWorkflowStateGroup()).isEqualTo(TeamWorkflowStateGroup.BACKLOG);
        assertThat(taskOfRelation.getTeam()).isSameAs(teamDto);
        RelatedTaskDto relatedTaskOfRelation = taskRelationDto.getRelatedTask();
        assertThat(relatedTaskOfRelation.getTaskId()).isEqualTo("task-2");
        assertThat(relatedTaskOfRelation.getTitle()).isEqualTo("Parent task");
        assertThat(relatedTaskOfRelation.getTeam()).isNull();
    }

    private Task buildTask(String taskId, String title, Team team) {
        Username ownerUsername = new Username();
        ownerUsername.setUsername("owner");
        Account owner = new Account();
        owner.setAccountId("account-owner");
        owner.setUsername(ownerUsername);
        Username workspaceUsername = new Username();
        workspaceUsername.setUsername("jinear-it");
        Workspace workspace = new Workspace();
        workspace.setUsername(workspaceUsername);
        TeamWorkflowStatus workflowStatus = new TeamWorkflowStatus();
        workflowStatus.setWorkflowStateGroup(TeamWorkflowStateGroup.BACKLOG);
        Task task = new Task();
        task.setTaskId(taskId);
        task.setTitle(title);
        task.setTeamId("team-1");
        task.setTeamTagNo(3);
        task.setOwnerId("account-owner");
        task.setOwner(owner);
        task.setWorkspace(workspace);
        task.setWorkflowStatus(workflowStatus);
        task.setTeam(team);
        return task;
    }
}

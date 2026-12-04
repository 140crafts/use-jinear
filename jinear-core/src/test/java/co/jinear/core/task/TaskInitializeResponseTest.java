package co.jinear.core.task;

import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.converter.task.TaskInitializeVoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.manager.task.TaskInitializeManager;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.MilestoneValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import co.jinear.core.validator.task.TaskTeamVisibilityTypeAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

class TaskInitializeResponseTest {

    private static final String CREATOR_ID = "creator";

    private final TaskInitializeService taskInitializeService = Mockito.mock(TaskInitializeService.class);
    private final TeamRetrieveService teamRetrieveService = Mockito.mock(TeamRetrieveService.class);
    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskInitializeVoConverter taskInitializeVoConverter = Mockito.mock(TaskInitializeVoConverter.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskInitializeManager manager = manager();

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CREATOR_ID);
        Mockito.when(teamRetrieveService.checkTeamExistenceWithState("ws-1", "team-1", TeamStateType.ACTIVE)).thenReturn(true);
        Mockito.when(taskInitializeVoConverter.map(any(TaskInitializeRequest.class))).thenReturn(new TaskInitializeVo());
        Mockito.when(taskInitializeService.initializeTaskAndReturnTaskId(any(TaskInitializeVo.class))).thenReturn("task-1");
        Mockito.when(taskRetrieveService.retrievePlain("parent-1")).thenReturn(parentInTheSameTeam());
    }

    @Test
    void theResponseIsTheNewTaskReadAgainAfterTheServiceWroteIt() {
        TaskDto newTaskReadAgain = newTaskWithParent(CREATOR_ID);
        Mockito.when(taskRetrieveService.retrieve("task-1")).thenReturn(newTaskReadAgain);

        TaskResponse response = manager.initializeTask(request());

        InOrder serviceWritesThenManagerReads = Mockito.inOrder(taskInitializeService, taskRetrieveService);
        serviceWritesThenManagerReads.verify(taskInitializeService).initializeTaskAndReturnTaskId(any(TaskInitializeVo.class));
        serviceWritesThenManagerReads.verify(taskRetrieveService).retrieve("task-1");
        assertThat(response.getTaskDto()).isSameAs(newTaskReadAgain);
    }

    @Test
    void theResponseStillMasksARelatedTaskThatIsHiddenFromTheCreator() {
        Mockito.when(taskRetrieveService.retrieve("task-1")).thenReturn(newTaskWithParent("someone-else"));
        Mockito.when(teamMemberRetrieveService.retrieveMembership("ws-1", "team-1", CREATOR_ID)).thenReturn(Optional.of(memberOfTeamThatShowsTasksOnlyToOwnerAssigneeAndAdmins()));

        TaskResponse response = manager.initializeTask(request());

        assertThat(response.getTaskDto().getRelations())
                .singleElement()
                .satisfies(relation -> {
                    assertThat(relation.getTaskRelationId()).isEqualTo("relation-1");
                    assertThat(relation.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
                    assertThat(relation.getRelatedTask()).isNull();
                });
    }

    private TaskDto newTaskWithParent(String parentOwnerId) {
        RelatedTaskDto parent = new RelatedTaskDto();
        parent.setTaskId("parent-1");
        parent.setOwnerId(parentOwnerId);
        parent.setTitle("Parent");
        TaskRelationDto subtaskOfParent = new TaskRelationDto();
        subtaskOfParent.setTaskRelationId("relation-1");
        subtaskOfParent.setRelationType(TaskRelationType.SUBTASK);
        subtaskOfParent.setRelatedTask(parent);
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId("ws-1");
        task.setTeamId("team-1");
        task.setOwnerId(CREATOR_ID);
        task.setRelations(Set.of(subtaskOfParent));
        return task;
    }

    private TeamMemberDto memberOfTeamThatShowsTasksOnlyToOwnerAssigneeAndAdmins() {
        TeamDto team = new TeamDto();
        team.setTeamId("team-1");
        team.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto member = new TeamMemberDto();
        member.setTeam(team);
        member.setRole(TeamMemberRoleType.MEMBER);
        return member;
    }

    private TaskInitializeRequest request() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId("ws-1");
        request.setTeamId("team-1");
        request.setTitle("Release");
        request.setSubTaskOf("parent-1");
        return request;
    }

    private TaskInitializeManager manager() {
        return new TaskInitializeManager(
                taskInitializeService,
                teamRetrieveService,
                sessionInfoService,
                Mockito.mock(WorkspaceValidator.class),
                Mockito.mock(TeamAccessValidator.class),
                taskInitializeVoConverter,
                Mockito.mock(TaskActivityService.class),
                Mockito.mock(TaskBoardAccessValidator.class),
                taskRetrieveService,
                Mockito.mock(TopicRetrieveService.class),
                Mockito.mock(ProjectAccessValidator.class),
                Mockito.mock(MilestoneValidator.class),
                Mockito.mock(TaskReminderOperationService.class),
                Mockito.mock(ReminderConverter.class),
                Mockito.mock(TaskCustomFieldRetrieveService.class),
                Mockito.mock(TaskCustomFieldValueValidator.class),
                Mockito.mock(TaskCustomFieldVoConverter.class),
                new TaskTeamVisibilityMaskService(teamMemberRetrieveService, new TaskTeamVisibilityTypeAccessValidator()),
                Mockito.mock(TaskAccessValidator.class));
    }

    private TaskDto parentInTheSameTeam() {
        TaskDto parent = new TaskDto();
        parent.setTaskId("parent-1");
        parent.setWorkspaceId("ws-1");
        parent.setTeamId("team-1");
        return parent;
    }
}

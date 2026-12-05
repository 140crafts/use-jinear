package co.jinear.core.task;

import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskTeamVisibilityTypeAccessValidator;
import org.mockito.Mockito;

import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public final class HiddenRelatedTaskFixture {

    public static final String VIEWER = "viewer";
    public static final String WORKSPACE_ID = "ws-1";
    public static final String TEAM_ID = "team-1";

    private HiddenRelatedTaskFixture() {
    }

    public static TaskTeamVisibilityMaskService maskServiceThatRetrievesMembershipsFrom(TeamMemberRetrieveService teamMemberRetrieveService) {
        return new TaskTeamVisibilityMaskService(teamMemberRetrieveService, new TaskTeamVisibilityTypeAccessValidator());
    }

    public static TeamMemberDto membershipOfViewerWhoSeesOnlyTheirOwnTasks() {
        TeamDto team = new TeamDto();
        team.setTeamId(TEAM_ID);
        team.setWorkspaceId(WORKSPACE_ID);
        team.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto membership = new TeamMemberDto();
        membership.setAccountId(VIEWER);
        membership.setWorkspaceId(WORKSPACE_ID);
        membership.setTeamId(TEAM_ID);
        membership.setTeam(team);
        membership.setRole(TeamMemberRoleType.MEMBER);
        return membership;
    }

    public static void viewerSeesOnlyTheirOwnTasksInTheTeam(TeamMemberRetrieveService teamMemberRetrieveService) {
        Mockito.when(teamMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, VIEWER, List.of(TEAM_ID))).thenReturn(List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks()));
    }

    public static TaskDto taskOfViewerWithASubtaskOfSomeoneElse() {
        RelatedTaskDto subtaskOfSomeoneElse = new RelatedTaskDto();
        subtaskOfSomeoneElse.setTaskId("subtask-of-someone-else");
        subtaskOfSomeoneElse.setOwnerId("someone-else");
        subtaskOfSomeoneElse.setTitle("Hidden title");
        TaskRelationDto subtaskRelation = new TaskRelationDto();
        subtaskRelation.setTaskRelationId("subtask-relation");
        subtaskRelation.setRelationType(TaskRelationType.SUBTASK);
        subtaskRelation.setTask(subtaskOfSomeoneElse);
        TaskDto task = new TaskDto();
        task.setTaskId("task-of-viewer");
        task.setOwnerId(VIEWER);
        task.setWorkspaceId(WORKSPACE_ID);
        task.setTeamId(TEAM_ID);
        task.setRelatedIn(new LinkedHashSet<>(List.of(subtaskRelation)));
        return task;
    }

    public static TaskRelationDto relationFromTaskOfViewerToTaskOfSomeoneElse() {
        RelatedTaskDto taskOfViewer = new RelatedTaskDto();
        taskOfViewer.setTaskId("task-of-viewer");
        taskOfViewer.setOwnerId(VIEWER);
        taskOfViewer.setTeamId(TEAM_ID);
        RelatedTaskDto taskOfSomeoneElse = new RelatedTaskDto();
        taskOfSomeoneElse.setTaskId("task-of-someone-else");
        taskOfSomeoneElse.setOwnerId("someone-else");
        taskOfSomeoneElse.setTeamId(TEAM_ID);
        taskOfSomeoneElse.setTitle("Hidden title");
        TaskRelationDto relation = new TaskRelationDto();
        relation.setTaskRelationId("relation-to-a-hidden-task");
        relation.setRelationType(TaskRelationType.SUBTASK);
        relation.setTaskId(taskOfViewer.getTaskId());
        relation.setTask(taskOfViewer);
        relation.setRelatedTaskId(taskOfSomeoneElse.getTaskId());
        relation.setRelatedTask(taskOfSomeoneElse);
        return relation;
    }

    public static void assertOnlyTheTaskOfSomeoneElseIsMasked(TaskRelationDto relation) {
        assertThat(relation.getTaskId()).isEqualTo("task-of-viewer");
        assertThat(relation.getTask()).isNotNull();
        assertThat(relation.getRelatedTaskId()).isNull();
        assertThat(relation.getRelatedTask()).isNull();
    }

    public static void assertTheSubtaskOfSomeoneElseIsMasked(TaskDto task) {
        assertThat(task.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTaskRelationId).isEqualTo("subtask-relation");
        assertThat(task.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNull();
    }
}

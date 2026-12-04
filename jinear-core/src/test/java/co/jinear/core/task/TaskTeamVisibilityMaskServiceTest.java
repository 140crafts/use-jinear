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
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class TaskTeamVisibilityMaskServiceTest {

    private static final String VIEWER = "viewer";

    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService = new TaskTeamVisibilityMaskService(teamMemberRetrieveService, new TaskTeamVisibilityTypeAccessValidator());

    private void viewerIsInTheTeamAs(TeamMemberRoleType role, TeamTaskVisibilityType taskVisibility) {
        TeamDto team = new TeamDto();
        team.setTeamId("team-1");
        team.setTaskVisibility(taskVisibility);
        TeamMemberDto viewerMembership = new TeamMemberDto();
        viewerMembership.setTeam(team);
        viewerMembership.setRole(role);
        Mockito.when(teamMemberRetrieveService.retrieveMembership("ws-1", "team-1", VIEWER)).thenReturn(Optional.of(viewerMembership));
    }

    private RelatedTaskDto relatedTaskOwnedBy(String ownerId) {
        RelatedTaskDto relatedTask = new RelatedTaskDto();
        relatedTask.setTaskId("task-of-" + ownerId);
        relatedTask.setOwnerId(ownerId);
        relatedTask.setTitle("Title of " + ownerId);
        return relatedTask;
    }

    private TaskRelationDto relationTo(String taskRelationId, RelatedTaskDto relatedTask) {
        TaskRelationDto relation = new TaskRelationDto();
        relation.setTaskRelationId(taskRelationId);
        relation.setRelationType(TaskRelationType.SUBTASK);
        relation.setRelatedTask(relatedTask);
        return relation;
    }

    private TaskRelationDto relatedInFrom(String taskRelationId, RelatedTaskDto task) {
        TaskRelationDto relation = new TaskRelationDto();
        relation.setTaskRelationId(taskRelationId);
        relation.setRelationType(TaskRelationType.SUBTASK);
        relation.setTask(task);
        return relation;
    }

    private TaskDto taskWithAParentAndASubtaskOf(String ownerId) {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId("ws-1");
        task.setTeamId("team-1");
        task.setRelations(new LinkedHashSet<>(List.of(relationTo("parent-relation", relatedTaskOwnedBy(ownerId)))));
        task.setRelatedIn(new LinkedHashSet<>(List.of(relatedInFrom("subtask-relation", relatedTaskOwnedBy(ownerId)))));
        return task;
    }

    private void assertOnlyIdAndTypeAreLeft(TaskRelationDto relation, String taskRelationId) {
        assertThat(relation.getTaskRelationId()).isEqualTo(taskRelationId);
        assertThat(relation.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
        assertThat(relation.getRelatedTask()).isNull();
        assertThat(relation.getTask()).isNull();
    }

    @Test
    void aMemberWhoSeesOnlyTheirOwnTasksGetsTheTasksOfOthersMaskedInBothDirections() {
        viewerIsInTheTeamAs(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        TaskDto maskedTask = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER, taskWithAParentAndASubtaskOf("someone-else"));

        assertThat(maskedTask.getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "parent-relation"));
        assertThat(maskedTask.getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "subtask-relation"));
    }

    @Test
    void aMemberWhoSeesOnlyTheirOwnTasksKeepsTheirOwnRelatedTasks() {
        viewerIsInTheTeamAs(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        TaskDto maskedTask = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER, taskWithAParentAndASubtaskOf(VIEWER));

        assertThat(maskedTask.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).extracting(RelatedTaskDto::getTitle).isEqualTo("Title of viewer");
        assertThat(maskedTask.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).extracting(RelatedTaskDto::getTitle).isEqualTo("Title of viewer");
    }

    @Test
    void aTeamAdminSeesAllRelatedTasks() {
        viewerIsInTheTeamAs(TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        TaskDto maskedTask = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER, taskWithAParentAndASubtaskOf("someone-else"));

        assertThat(maskedTask.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTask.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNotNull();
    }

    @Test
    void aMemberOfATeamThatShowsAllTasksSeesAllRelatedTasks() {
        viewerIsInTheTeamAs(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);

        TaskDto maskedTask = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER, taskWithAParentAndASubtaskOf("someone-else"));

        assertThat(maskedTask.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTask.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNotNull();
    }

    @Test
    void anAccountOutsideTheTeamGetsAllRelatedTasksMaskedEvenItsOwn() {
        Mockito.when(teamMemberRetrieveService.retrieveMembership("ws-1", "team-1", VIEWER)).thenReturn(Optional.empty());

        TaskDto maskedTask = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER, taskWithAParentAndASubtaskOf(VIEWER));

        assertThat(maskedTask.getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "parent-relation"));
        assertThat(maskedTask.getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "subtask-relation"));
    }

    @Test
    void aTaskWithoutRelationsGetsEmptySets() {
        viewerIsInTheTeamAs(TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskWithoutRelations = new TaskDto();
        taskWithoutRelations.setWorkspaceId("ws-1");
        taskWithoutRelations.setTeamId("team-1");

        TaskDto maskedTask = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER, taskWithoutRelations);

        assertThat(maskedTask.getRelations()).isEmpty();
        assertThat(maskedTask.getRelatedIn()).isEmpty();
    }
}

package co.jinear.core.task;

import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskTeamVisibilityMaskServiceTest {

    private static final String VIEWER = "viewer";

    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService = new TaskTeamVisibilityMaskService(teamMemberRetrieveService, new TaskTeamVisibilityTypeAccessValidator());

    private TeamMemberDto membershipOfViewerIn(String teamId, TeamMemberRoleType role, TeamTaskVisibilityType taskVisibility) {
        TeamDto team = new TeamDto();
        team.setTeamId(teamId);
        team.setTaskVisibility(taskVisibility);
        TeamMemberDto viewerMembership = new TeamMemberDto();
        viewerMembership.setTeamId(teamId);
        viewerMembership.setTeam(team);
        viewerMembership.setRole(role);
        return viewerMembership;
    }

    private void viewerIsInTheTeamAs(TeamMemberRoleType role, TeamTaskVisibilityType taskVisibility) {
        TeamMemberDto viewerMembership = membershipOfViewerIn("team-1", role, taskVisibility);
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

    private RelatedTaskDto relatedTaskInTeamOwnedBy(String teamId, String ownerId) {
        RelatedTaskDto relatedTask = relatedTaskOwnedBy(ownerId);
        relatedTask.setTeamId(teamId);
        return relatedTask;
    }

    private TaskRelationDto relationBetween(String taskRelationId, RelatedTaskDto task, RelatedTaskDto relatedTask) {
        TaskRelationDto relation = new TaskRelationDto();
        relation.setTaskRelationId(taskRelationId);
        relation.setRelationType(TaskRelationType.SUBTASK);
        relation.setTaskId(task.getTaskId());
        relation.setTask(task);
        relation.setRelatedTaskId(relatedTask.getTaskId());
        relation.setRelatedTask(relatedTask);
        return relation;
    }

    private WorkspaceActivityDto activityOfANewRelation(TaskRelationDto relation) {
        WorkspaceActivityDto activity = new WorkspaceActivityDto();
        activity.setTeamId(relation.getTask().getTeamId());
        activity.setNewTaskRelationDto(relation);
        return activity;
    }

    private WorkspaceActivityDto activityOfARemovedRelation(TaskRelationDto relation) {
        WorkspaceActivityDto activity = new WorkspaceActivityDto();
        activity.setTeamId(relation.getTask().getTeamId());
        activity.setOldTaskRelationDto(relation);
        return activity;
    }

    private TaskRelationDto relatedInFrom(String taskRelationId, RelatedTaskDto task) {
        TaskRelationDto relation = new TaskRelationDto();
        relation.setTaskRelationId(taskRelationId);
        relation.setRelationType(TaskRelationType.SUBTASK);
        relation.setTask(task);
        return relation;
    }

    private TaskDto taskWithAParentAndASubtaskOf(String ownerId) {
        return taskInTeamWithAParentAndASubtaskOf("team-1", ownerId);
    }

    private TaskDto taskInTeamWithAParentAndASubtaskOf(String teamId, String ownerId) {
        TaskDto task = new TaskDto();
        task.setTaskId("task-in-" + teamId);
        task.setWorkspaceId("ws-1");
        task.setTeamId(teamId);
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

    @Test
    void eachTaskInAListIsMaskedByTheMembershipOfTheViewerInTheTeamOfThatTask() {
        TeamMemberDto adminMembership = membershipOfViewerIn("team-admin", TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto memberMembership = membershipOfViewerIn("team-member", TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskInTeamOfAdmin = taskInTeamWithAParentAndASubtaskOf("team-admin", "someone-else");
        TaskDto taskInTeamOfMember = taskInTeamWithAParentAndASubtaskOf("team-member", "someone-else");

        List<TaskDto> maskedTasks = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER, List.of(adminMembership, memberMembership), List.of(taskInTeamOfAdmin, taskInTeamOfMember));

        assertThat(maskedTasks.get(0).getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTasks.get(0).getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNotNull();
        assertThat(maskedTasks.get(1).getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "parent-relation"));
        assertThat(maskedTasks.get(1).getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "subtask-relation"));
    }

    @Test
    void aTaskInAListFromATeamWithoutAMembershipOfTheViewerGetsAllRelatedTasksMasked() {
        TeamMemberDto membershipInAnotherTeam = membershipOfViewerIn("another-team", TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);

        List<TaskDto> maskedTasks = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER, List.of(membershipInAnotherTeam), List.of(taskWithAParentAndASubtaskOf(VIEWER)));

        assertThat(maskedTasks.getFirst().getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "parent-relation"));
        assertThat(maskedTasks.getFirst().getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "subtask-relation"));
    }

    @Test
    void aListUsesTheGivenMembershipsAndRetrievesNoMembership() {
        TeamMemberDto memberMembership = membershipOfViewerIn("team-1", TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);

        taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER, List.of(memberMembership), List.of(taskWithAParentAndASubtaskOf("someone-else")));

        Mockito.verifyNoInteractions(teamMemberRetrieveService);
    }

    @Test
    void aListWithoutMembershipsRetrievesTheMembershipsOfTheViewerInTheTeamsOfTheTasksWithOneQueryForEachWorkspace() {
        TaskDto taskInTeamOfAdmin = taskInTeamWithAParentAndASubtaskOf("team-admin", "someone-else");
        TaskDto otherTaskInTeamOfAdmin = taskInTeamWithAParentAndASubtaskOf("team-admin", "someone-else");
        TaskDto taskInTeamOfMember = taskInTeamWithAParentAndASubtaskOf("team-member", "someone-else");
        List<TeamMemberDto> membershipsOfViewer = List.of(
                membershipOfViewerIn("team-admin", TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS),
                membershipOfViewerIn("team-member", TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS));
        Mockito.when(teamMemberRetrieveService.retrieveMemberships(Mockito.eq("ws-1"), Mockito.eq(VIEWER), Mockito.argThat(teamIds -> Set.copyOf(teamIds).equals(Set.of("team-admin", "team-member")))))
                .thenReturn(membershipsOfViewer);

        List<TaskDto> maskedTasks = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER, List.of(taskInTeamOfAdmin, otherTaskInTeamOfAdmin, taskInTeamOfMember));

        Mockito.verify(teamMemberRetrieveService, Mockito.times(1)).retrieveMemberships(Mockito.any(), Mockito.any(), Mockito.any());
        assertThat(maskedTasks.get(0).getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTasks.get(1).getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTasks.get(2).getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, "parent-relation"));
    }

    @Test
    void anEmptyListWithoutMembershipsRetrievesNoMembership() {
        taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER, List.of());

        Mockito.verifyNoInteractions(teamMemberRetrieveService);
    }

    @Test
    void aRelationActivityKeepsTheTaskTheViewerSeesAndMasksTheHiddenTaskOnEitherSide() {
        TeamMemberDto memberMembership = membershipOfViewerIn("team-1", TeamMemberRoleType.MEMBER, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskRelationDto newRelationToAHiddenTask = relationBetween("new-relation", relatedTaskInTeamOwnedBy("team-1", VIEWER), relatedTaskInTeamOwnedBy("team-1", "someone-else"));
        TaskRelationDto removedRelationFromAHiddenTask = relationBetween("removed-relation", relatedTaskInTeamOwnedBy("team-1", "someone-else"), relatedTaskInTeamOwnedBy("team-1", VIEWER));

        List<WorkspaceActivityDto> maskedActivities = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(VIEWER, List.of(memberMembership), List.of(activityOfANewRelation(newRelationToAHiddenTask), activityOfARemovedRelation(removedRelationFromAHiddenTask)));

        TaskRelationDto maskedNewRelation = maskedActivities.get(0).getNewTaskRelationDto();
        assertThat(maskedNewRelation.getTaskId()).isEqualTo("task-of-viewer");
        assertThat(maskedNewRelation.getTask()).extracting(RelatedTaskDto::getTitle).isEqualTo("Title of viewer");
        assertThat(maskedNewRelation.getRelatedTaskId()).isNull();
        assertThat(maskedNewRelation.getRelatedTask()).isNull();
        TaskRelationDto maskedRemovedRelation = maskedActivities.get(1).getOldTaskRelationDto();
        assertThat(maskedRemovedRelation.getTaskId()).isNull();
        assertThat(maskedRemovedRelation.getTask()).isNull();
        assertThat(maskedRemovedRelation.getRelatedTaskId()).isEqualTo("task-of-viewer");
        assertThat(maskedRemovedRelation.getRelatedTask()).extracting(RelatedTaskDto::getTitle).isEqualTo("Title of viewer");
    }

    @Test
    void aTeamAdminSeesBothTasksOfARelationActivity() {
        TeamMemberDto adminMembership = membershipOfViewerIn("team-1", TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskRelationDto relationBetweenTasksOfOthers = relationBetween("new-relation", relatedTaskInTeamOwnedBy("team-1", "someone-else"), relatedTaskInTeamOwnedBy("team-1", "another-one"));

        List<WorkspaceActivityDto> maskedActivities = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(VIEWER, List.of(adminMembership), List.of(activityOfANewRelation(relationBetweenTasksOfOthers)));

        TaskRelationDto relation = maskedActivities.getFirst().getNewTaskRelationDto();
        assertThat(relation.getTask()).isNotNull();
        assertThat(relation.getRelatedTask()).isNotNull();
    }

    @Test
    void aRelationActivityInATeamWithoutAMembershipOfTheViewerMasksBothTasks() {
        TeamMemberDto membershipInAnotherTeam = membershipOfViewerIn("another-team", TeamMemberRoleType.ADMIN, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS);
        TaskRelationDto relationBetweenTasksOfViewer = relationBetween("new-relation", relatedTaskInTeamOwnedBy("team-1", VIEWER), relatedTaskInTeamOwnedBy("team-1", VIEWER));

        List<WorkspaceActivityDto> maskedActivities = taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(VIEWER, List.of(membershipInAnotherTeam), List.of(activityOfANewRelation(relationBetweenTasksOfViewer)));

        TaskRelationDto relation = maskedActivities.getFirst().getNewTaskRelationDto();
        assertThat(relation.getTaskRelationId()).isEqualTo("new-relation");
        assertThat(relation.getTask()).isNull();
        assertThat(relation.getRelatedTask()).isNull();
    }
}

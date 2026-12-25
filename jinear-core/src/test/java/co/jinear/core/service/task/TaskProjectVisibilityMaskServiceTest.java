package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.validator.task.TaskProjectVisibilityTypeAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskProjectVisibilityMaskServiceTest extends BaseTest {

    private static final String VIEWER_ACCOUNT_ID = "viewer";
    private static final String OTHER_ACCOUNT_ID = "someone-else";
    private static final String ANOTHER_ACCOUNT_ID = "another-one";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String TEAM_ID = "team-1";
    private static final String ADMIN_TEAM_ID = "team-admin";
    private static final String MEMBER_TEAM_ID = "team-member";
    private static final String ANOTHER_TEAM_ID = "another-team";
    private static final String PARENT_RELATION_ID = "parent-relation";
    private static final String SUBTASK_RELATION_ID = "subtask-relation";
    private static final String NEW_RELATION_ID = "new-relation";
    private static final String REMOVED_RELATION_ID = "removed-relation";
    private static final String TASK_OF_VIEWER_ID = "task-of-viewer";
    private static final String TITLE_OF_VIEWER_TASK = "Title of viewer";

    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    @BeforeEach
    void setUp() {
        TaskProjectVisibilityTypeAccessValidator taskProjectVisibilityTypeAccessValidator = new TaskProjectVisibilityTypeAccessValidator();
        taskProjectVisibilityMaskService = new TaskProjectVisibilityMaskService(
                projectMemberRetrieveService,
                taskProjectVisibilityTypeAccessValidator
        );
    }

    @Test
    void should_mask_tasks_of_others_in_both_directions_when_member_sees_only_own_tasks() {
        viewerIsInTheTeamAs(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskDto = taskWithAParentAndASubtaskOf(OTHER_ACCOUNT_ID);

        TaskDto maskedTask = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER_ACCOUNT_ID, taskDto);

        assertThat(maskedTask.getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, PARENT_RELATION_ID));
        assertThat(maskedTask.getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, SUBTASK_RELATION_ID));
    }

    @Test
    void should_keep_own_related_tasks_when_member_sees_only_own_tasks() {
        viewerIsInTheTeamAs(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskDto = taskWithAParentAndASubtaskOf(VIEWER_ACCOUNT_ID);

        TaskDto maskedTask = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER_ACCOUNT_ID, taskDto);

        assertThat(maskedTask.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).extracting(RelatedTaskDto::getTitle).isEqualTo(TITLE_OF_VIEWER_TASK);
        assertThat(maskedTask.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).extracting(RelatedTaskDto::getTitle).isEqualTo(TITLE_OF_VIEWER_TASK);
    }

    @Test
    void should_keep_all_related_tasks_when_viewer_is_team_admin() {
        viewerIsInTheTeamAs(ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskDto = taskWithAParentAndASubtaskOf(OTHER_ACCOUNT_ID);

        TaskDto maskedTask = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER_ACCOUNT_ID, taskDto);

        assertThat(maskedTask.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTask.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNotNull();
    }

    @Test
    void should_keep_all_related_tasks_when_team_shows_all_tasks_to_members() {
        viewerIsInTheTeamAs(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TaskDto taskDto = taskWithAParentAndASubtaskOf(OTHER_ACCOUNT_ID);

        TaskDto maskedTask = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER_ACCOUNT_ID, taskDto);

        assertThat(maskedTask.getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTask.getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNotNull();
    }

    @Test
    void should_mask_all_related_tasks_even_own_ones_when_account_is_outside_the_team() {
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, VIEWER_ACCOUNT_ID)).thenReturn(Optional.empty());
        TaskDto taskDto = taskWithAParentAndASubtaskOf(VIEWER_ACCOUNT_ID);

        TaskDto maskedTask = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER_ACCOUNT_ID, taskDto);

        assertThat(maskedTask.getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, PARENT_RELATION_ID));
        assertThat(maskedTask.getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, SUBTASK_RELATION_ID));
    }

    @Test
    void should_set_empty_relation_sets_when_task_has_no_relations() {
        viewerIsInTheTeamAs(ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskWithoutRelations = new TaskDto();
        taskWithoutRelations.setWorkspaceId(WORKSPACE_ID);
        taskWithoutRelations.setTeamId(TEAM_ID);

        TaskDto maskedTask = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(VIEWER_ACCOUNT_ID, taskWithoutRelations);

        assertThat(maskedTask.getRelations()).isEmpty();
        assertThat(maskedTask.getRelatedIn()).isEmpty();
    }

    @Test
    void should_mask_each_task_in_list_by_membership_of_viewer_in_team_of_that_task() {
        TeamMemberDto adminMembership = membershipOfViewerIn(ADMIN_TEAM_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto memberMembership = membershipOfViewerIn(MEMBER_TEAM_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskDto taskInTeamOfAdmin = taskInTeamWithAParentAndASubtaskOf(ADMIN_TEAM_ID, OTHER_ACCOUNT_ID);
        TaskDto taskInTeamOfMember = taskInTeamWithAParentAndASubtaskOf(MEMBER_TEAM_ID, OTHER_ACCOUNT_ID);
        List<TeamMemberDto> membershipsOfViewer = List.of(adminMembership, memberMembership);
        List<TaskDto> taskDtos = List.of(taskInTeamOfAdmin, taskInTeamOfMember);

        List<TaskDto> maskedTasks = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER_ACCOUNT_ID, membershipsOfViewer, taskDtos);

        assertThat(maskedTasks.get(0).getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTasks.get(0).getRelatedIn()).singleElement().extracting(TaskRelationDto::getTask).isNotNull();
        assertThat(maskedTasks.get(1).getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, PARENT_RELATION_ID));
        assertThat(maskedTasks.get(1).getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, SUBTASK_RELATION_ID));
    }

    @Test
    void should_mask_all_related_tasks_of_listed_task_when_viewer_has_no_membership_in_its_team() {
        TeamMemberDto membershipInAnotherTeam = membershipOfViewerIn(ANOTHER_TEAM_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TaskDto taskDto = taskWithAParentAndASubtaskOf(VIEWER_ACCOUNT_ID);
        List<TeamMemberDto> membershipsOfViewer = List.of(membershipInAnotherTeam);
        List<TaskDto> taskDtos = List.of(taskDto);

        List<TaskDto> maskedTasks = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER_ACCOUNT_ID, membershipsOfViewer, taskDtos);

        assertThat(maskedTasks.getFirst().getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, PARENT_RELATION_ID));
        assertThat(maskedTasks.getFirst().getRelatedIn()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, SUBTASK_RELATION_ID));
    }

    @Test
    void should_use_given_memberships_and_retrieve_no_membership_when_masking_list() {
        TeamMemberDto memberMembership = membershipOfViewerIn(TEAM_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TaskDto taskDto = taskWithAParentAndASubtaskOf(OTHER_ACCOUNT_ID);
        List<TeamMemberDto> membershipsOfViewer = List.of(memberMembership);
        List<TaskDto> taskDtos = List.of(taskDto);

        taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER_ACCOUNT_ID, membershipsOfViewer, taskDtos);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_retrieve_memberships_of_viewer_with_one_query_for_each_workspace_when_list_has_no_memberships() {
        TaskDto taskInTeamOfAdmin = taskInTeamWithAParentAndASubtaskOf(ADMIN_TEAM_ID, OTHER_ACCOUNT_ID);
        TaskDto otherTaskInTeamOfAdmin = taskInTeamWithAParentAndASubtaskOf(ADMIN_TEAM_ID, OTHER_ACCOUNT_ID);
        TaskDto taskInTeamOfMember = taskInTeamWithAParentAndASubtaskOf(MEMBER_TEAM_ID, OTHER_ACCOUNT_ID);
        TeamMemberDto adminMembership = membershipOfViewerIn(ADMIN_TEAM_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto memberMembership = membershipOfViewerIn(MEMBER_TEAM_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        List<TeamMemberDto> membershipsOfViewer = List.of(adminMembership, memberMembership);
        Set<String> teamIdsOfTasks = Set.of(ADMIN_TEAM_ID, MEMBER_TEAM_ID);
        List<TaskDto> taskDtos = List.of(taskInTeamOfAdmin, otherTaskInTeamOfAdmin, taskInTeamOfMember);
        when(projectMemberRetrieveService.retrieveMemberships(eq(WORKSPACE_ID), eq(VIEWER_ACCOUNT_ID), argThat(teamIds -> teamIdsOfTasks.equals(Set.copyOf(teamIds)))))
                .thenReturn(membershipsOfViewer);

        List<TaskDto> maskedTasks = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER_ACCOUNT_ID, taskDtos);

        verify(projectMemberRetrieveService, times(1)).retrieveMemberships(any(), any(), any());
        assertThat(maskedTasks.get(0).getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTasks.get(1).getRelations()).singleElement().extracting(TaskRelationDto::getRelatedTask).isNotNull();
        assertThat(maskedTasks.get(2).getRelations()).singleElement().satisfies(relation -> assertOnlyIdAndTypeAreLeft(relation, PARENT_RELATION_ID));
    }

    @Test
    void should_retrieve_no_membership_when_list_without_memberships_is_empty() {
        List<TaskDto> taskDtos = List.of();

        taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(VIEWER_ACCOUNT_ID, taskDtos);

        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_keep_visible_task_and_mask_hidden_task_on_either_side_of_relation_activity() {
        TeamMemberDto memberMembership = membershipOfViewerIn(TEAM_ID, ProjectMemberRoleType.MEMBER, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        RelatedTaskDto taskOfViewer = relatedTaskInTeamOwnedBy(TEAM_ID, VIEWER_ACCOUNT_ID);
        RelatedTaskDto hiddenTask = relatedTaskInTeamOwnedBy(TEAM_ID, OTHER_ACCOUNT_ID);
        RelatedTaskDto otherTaskOfViewer = relatedTaskInTeamOwnedBy(TEAM_ID, VIEWER_ACCOUNT_ID);
        RelatedTaskDto otherHiddenTask = relatedTaskInTeamOwnedBy(TEAM_ID, OTHER_ACCOUNT_ID);
        TaskRelationDto newRelationToAHiddenTask = relationBetween(NEW_RELATION_ID, taskOfViewer, hiddenTask);
        TaskRelationDto removedRelationFromAHiddenTask = relationBetween(REMOVED_RELATION_ID, otherHiddenTask, otherTaskOfViewer);
        WorkspaceActivityDto newRelationActivity = activityOfANewRelation(newRelationToAHiddenTask);
        WorkspaceActivityDto removedRelationActivity = activityOfARemovedRelation(removedRelationFromAHiddenTask);
        List<TeamMemberDto> membershipsOfViewer = List.of(memberMembership);
        List<WorkspaceActivityDto> workspaceActivityDtos = List.of(newRelationActivity, removedRelationActivity);

        List<WorkspaceActivityDto> maskedActivities = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(VIEWER_ACCOUNT_ID, membershipsOfViewer, workspaceActivityDtos);

        TaskRelationDto maskedNewRelation = maskedActivities.get(0).getNewTaskRelationDto();
        assertThat(maskedNewRelation.getTaskId()).isEqualTo(TASK_OF_VIEWER_ID);
        assertThat(maskedNewRelation.getTask()).extracting(RelatedTaskDto::getTitle).isEqualTo(TITLE_OF_VIEWER_TASK);
        assertThat(maskedNewRelation.getRelatedTaskId()).isNull();
        assertThat(maskedNewRelation.getRelatedTask()).isNull();
        TaskRelationDto maskedRemovedRelation = maskedActivities.get(1).getOldTaskRelationDto();
        assertThat(maskedRemovedRelation.getTaskId()).isNull();
        assertThat(maskedRemovedRelation.getTask()).isNull();
        assertThat(maskedRemovedRelation.getRelatedTaskId()).isEqualTo(TASK_OF_VIEWER_ID);
        assertThat(maskedRemovedRelation.getRelatedTask()).extracting(RelatedTaskDto::getTitle).isEqualTo(TITLE_OF_VIEWER_TASK);
    }

    @Test
    void should_keep_both_tasks_of_relation_activity_when_viewer_is_team_admin() {
        TeamMemberDto adminMembership = membershipOfViewerIn(TEAM_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        RelatedTaskDto taskOfOther = relatedTaskInTeamOwnedBy(TEAM_ID, OTHER_ACCOUNT_ID);
        RelatedTaskDto taskOfAnother = relatedTaskInTeamOwnedBy(TEAM_ID, ANOTHER_ACCOUNT_ID);
        TaskRelationDto relationBetweenTasksOfOthers = relationBetween(NEW_RELATION_ID, taskOfOther, taskOfAnother);
        WorkspaceActivityDto newRelationActivity = activityOfANewRelation(relationBetweenTasksOfOthers);
        List<TeamMemberDto> membershipsOfViewer = List.of(adminMembership);
        List<WorkspaceActivityDto> workspaceActivityDtos = List.of(newRelationActivity);

        List<WorkspaceActivityDto> maskedActivities = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(VIEWER_ACCOUNT_ID, membershipsOfViewer, workspaceActivityDtos);

        TaskRelationDto relation = maskedActivities.getFirst().getNewTaskRelationDto();
        assertThat(relation.getTask()).isNotNull();
        assertThat(relation.getRelatedTask()).isNotNull();
    }

    @Test
    void should_mask_both_tasks_of_relation_activity_when_viewer_has_no_membership_in_its_team() {
        TeamMemberDto membershipInAnotherTeam = membershipOfViewerIn(ANOTHER_TEAM_ID, ProjectMemberRoleType.ADMIN, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        RelatedTaskDto taskOfViewer = relatedTaskInTeamOwnedBy(TEAM_ID, VIEWER_ACCOUNT_ID);
        RelatedTaskDto otherTaskOfViewer = relatedTaskInTeamOwnedBy(TEAM_ID, VIEWER_ACCOUNT_ID);
        TaskRelationDto relationBetweenTasksOfViewer = relationBetween(NEW_RELATION_ID, taskOfViewer, otherTaskOfViewer);
        WorkspaceActivityDto newRelationActivity = activityOfANewRelation(relationBetweenTasksOfViewer);
        List<TeamMemberDto> membershipsOfViewer = List.of(membershipInAnotherTeam);
        List<WorkspaceActivityDto> workspaceActivityDtos = List.of(newRelationActivity);

        List<WorkspaceActivityDto> maskedActivities = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(VIEWER_ACCOUNT_ID, membershipsOfViewer, workspaceActivityDtos);

        TaskRelationDto relation = maskedActivities.getFirst().getNewTaskRelationDto();
        assertThat(relation.getTaskRelationId()).isEqualTo(NEW_RELATION_ID);
        assertThat(relation.getTask()).isNull();
        assertThat(relation.getRelatedTask()).isNull();
    }

    private TeamMemberDto membershipOfViewerIn(String teamId, ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(teamId);
        teamDto.setTaskVisibility(taskVisibility);
        TeamMemberDto viewerMembership = new TeamMemberDto();
        viewerMembership.setTeamId(teamId);
        viewerMembership.setTeam(teamDto);
        viewerMembership.setRole(role);
        return viewerMembership;
    }

    private void viewerIsInTheTeamAs(ProjectMemberRoleType role, ProjectTaskVisibilityType taskVisibility) {
        TeamMemberDto viewerMembership = membershipOfViewerIn(TEAM_ID, role, taskVisibility);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, VIEWER_ACCOUNT_ID)).thenReturn(Optional.of(viewerMembership));
    }

    private RelatedTaskDto relatedTaskOwnedBy(String ownerId) {
        RelatedTaskDto relatedTaskDto = new RelatedTaskDto();
        relatedTaskDto.setTaskId("task-of-" + ownerId);
        relatedTaskDto.setOwnerId(ownerId);
        relatedTaskDto.setTitle("Title of " + ownerId);
        return relatedTaskDto;
    }

    private RelatedTaskDto relatedTaskInTeamOwnedBy(String teamId, String ownerId) {
        RelatedTaskDto relatedTaskDto = relatedTaskOwnedBy(ownerId);
        relatedTaskDto.setTeamId(teamId);
        return relatedTaskDto;
    }

    private TaskRelationDto relationTo(String taskRelationId, RelatedTaskDto relatedTaskDto) {
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        taskRelationDto.setTaskRelationId(taskRelationId);
        taskRelationDto.setRelationType(TaskRelationType.SUBTASK);
        taskRelationDto.setRelatedTask(relatedTaskDto);
        return taskRelationDto;
    }

    private TaskRelationDto relatedInFrom(String taskRelationId, RelatedTaskDto taskDto) {
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        taskRelationDto.setTaskRelationId(taskRelationId);
        taskRelationDto.setRelationType(TaskRelationType.SUBTASK);
        taskRelationDto.setTask(taskDto);
        return taskRelationDto;
    }

    private TaskRelationDto relationBetween(String taskRelationId, RelatedTaskDto taskDto, RelatedTaskDto relatedTaskDto) {
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        taskRelationDto.setTaskRelationId(taskRelationId);
        taskRelationDto.setRelationType(TaskRelationType.SUBTASK);
        taskRelationDto.setTaskId(taskDto.getTaskId());
        taskRelationDto.setTask(taskDto);
        taskRelationDto.setRelatedTaskId(relatedTaskDto.getTaskId());
        taskRelationDto.setRelatedTask(relatedTaskDto);
        return taskRelationDto;
    }

    private WorkspaceActivityDto activityOfANewRelation(TaskRelationDto taskRelationDto) {
        RelatedTaskDto taskOfRelation = taskRelationDto.getTask();
        WorkspaceActivityDto workspaceActivityDto = new WorkspaceActivityDto();
        workspaceActivityDto.setTeamId(taskOfRelation.getTeamId());
        workspaceActivityDto.setNewTaskRelationDto(taskRelationDto);
        return workspaceActivityDto;
    }

    private WorkspaceActivityDto activityOfARemovedRelation(TaskRelationDto taskRelationDto) {
        RelatedTaskDto taskOfRelation = taskRelationDto.getTask();
        WorkspaceActivityDto workspaceActivityDto = new WorkspaceActivityDto();
        workspaceActivityDto.setTeamId(taskOfRelation.getTeamId());
        workspaceActivityDto.setOldTaskRelationDto(taskRelationDto);
        return workspaceActivityDto;
    }

    private TaskDto taskWithAParentAndASubtaskOf(String ownerId) {
        return taskInTeamWithAParentAndASubtaskOf(TEAM_ID, ownerId);
    }

    private TaskDto taskInTeamWithAParentAndASubtaskOf(String teamId, String ownerId) {
        RelatedTaskDto parentTask = relatedTaskOwnedBy(ownerId);
        RelatedTaskDto subtask = relatedTaskOwnedBy(ownerId);
        TaskRelationDto parentRelation = relationTo(PARENT_RELATION_ID, parentTask);
        TaskRelationDto subtaskRelation = relatedInFrom(SUBTASK_RELATION_ID, subtask);
        List<TaskRelationDto> relations = List.of(parentRelation);
        List<TaskRelationDto> relatedIn = List.of(subtaskRelation);
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId("task-in-" + teamId);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setTeamId(teamId);
        taskDto.setRelations(new LinkedHashSet<>(relations));
        taskDto.setRelatedIn(new LinkedHashSet<>(relatedIn));
        return taskDto;
    }

    private void assertOnlyIdAndTypeAreLeft(TaskRelationDto taskRelationDto, String taskRelationId) {
        assertThat(taskRelationDto.getTaskRelationId()).isEqualTo(taskRelationId);
        assertThat(taskRelationDto.getRelationType()).isEqualTo(TaskRelationType.SUBTASK);
        assertThat(taskRelationDto.getRelatedTask()).isNull();
        assertThat(taskRelationDto.getTask()).isNull();
    }
}

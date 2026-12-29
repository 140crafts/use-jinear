package co.jinear.core.task;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.validator.task.TaskProjectVisibilityTypeAccessValidator;
import org.mockito.Mockito;

import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public final class HiddenRelatedTaskFixture {

    public static final String VIEWER = "viewer";
    public static final String WORKSPACE_ID = "ws-1";
    public static final String PROJECT_ID = "project-1";

    private HiddenRelatedTaskFixture() {
    }

    public static TaskProjectVisibilityMaskService maskServiceThatRetrievesMembershipsFrom(ProjectMemberRetrieveService projectMemberRetrieveService) {
        return new TaskProjectVisibilityMaskService(projectMemberRetrieveService, new TaskProjectVisibilityTypeAccessValidator());
    }

    public static ProjectMemberDto membershipOfViewerWhoSeesOnlyTheirOwnTasks() {
        ProjectDto project = new ProjectDto();
        project.setProjectId(PROJECT_ID);
        project.setWorkspaceId(WORKSPACE_ID);
        project.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setAccountId(VIEWER);
        membership.setWorkspaceId(WORKSPACE_ID);
        membership.setProjectId(PROJECT_ID);
        membership.setProject(project);
        membership.setRole(ProjectMemberRoleType.MEMBER);
        return membership;
    }

    public static void viewerSeesOnlyTheirOwnTasksInTheProject(ProjectMemberRetrieveService projectMemberRetrieveService) {
        Mockito.when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, VIEWER, List.of(PROJECT_ID))).thenReturn(List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks()));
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
        task.setProjectId(PROJECT_ID);
        task.setRelatedIn(new LinkedHashSet<>(List.of(subtaskRelation)));
        return task;
    }

    public static TaskRelationDto relationFromTaskOfViewerToTaskOfSomeoneElse() {
        RelatedTaskDto taskOfViewer = new RelatedTaskDto();
        taskOfViewer.setTaskId("task-of-viewer");
        taskOfViewer.setOwnerId(VIEWER);
        taskOfViewer.setProjectId(PROJECT_ID);
        RelatedTaskDto taskOfSomeoneElse = new RelatedTaskDto();
        taskOfSomeoneElse.setTaskId("task-of-someone-else");
        taskOfSomeoneElse.setOwnerId("someone-else");
        taskOfSomeoneElse.setProjectId(PROJECT_ID);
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

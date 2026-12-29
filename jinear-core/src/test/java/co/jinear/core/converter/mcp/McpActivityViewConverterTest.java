package co.jinear.core.converter.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.mcp.view.McpActivityView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class McpActivityViewConverterTest extends BaseTest {

    private McpActivityViewConverter mcpActivityViewConverter;

    @BeforeEach
    void setUp() {
        mcpActivityViewConverter = new McpActivityViewConverter();
    }

    @Test
    void should_show_status_names_and_hide_body_revision_ids() {
        WorkspaceActivityDto statusChange = activity(WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS, "status-1", "status-2");
        statusChange.setOldWorkflowStatusDto(status("Backlog"));
        statusChange.setNewWorkflowStatusDto(status("In progress"));
        WorkspaceActivityDto bodyEdit = activity(WorkspaceActivityType.EDIT_TASK_DESC, "richtext-1", "richtext-2");

        McpActivityView statusView = mcpActivityViewConverter.activity(statusChange);
        McpActivityView bodyView = mcpActivityViewConverter.activity(bodyEdit);

        assertThat(statusView.getOldValue()).isEqualTo("Backlog");
        assertThat(statusView.getNewValue()).isEqualTo("In progress");
        assertThat(statusView.getTaskTitle()).isEqualTo("[ENG-1] Ship it");
        assertThat(bodyView.getOldValue()).isNull();
        assertThat(bodyView.getNewValue()).isNull();
    }

    @Test
    void should_carry_the_identity_fields_and_the_performer() {
        WorkspaceActivityDto dto = activity(WorkspaceActivityType.EDIT_TASK_TITLE, "Old title", "New title");
        dto.setWorkspaceId("workspace-1");
        dto.setProjectId("project-1");
        dto.setTaskId("task-1");
        dto.setGroupLink("https://app.jinear.co/acme/task/ENG-1");
        dto.setPerformedBy("account-1");
        dto.setPerformedByAccount(account("ali"));
        dto.setCreatedDate(Date.from(Instant.parse("2026-11-01T09:30:00Z")));

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getActivityId()).isEqualTo("activity-1");
        assertThat(view.getType()).isEqualTo("EDIT_TASK_TITLE");
        assertThat(view.getCreatedAt()).isEqualTo("2026-11-01T09:30:00Z");
        assertThat(view.getPerformedBy()).isEqualTo("account-1");
        assertThat(view.getPerformedByUsername()).isEqualTo("ali");
        assertThat(view.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(view.getProjectId()).isEqualTo("project-1");
        assertThat(view.getTaskId()).isEqualTo("task-1");
        assertThat(view.getTaskUrl()).isEqualTo("https://app.jinear.co/acme/task/ENG-1");
        assertThat(view.getOldValue()).isEqualTo("Old title");
        assertThat(view.getNewValue()).isEqualTo("New title");
        assertThat(view.getSubject()).isNull();
    }

    @Test
    void should_show_topic_names() {
        WorkspaceActivityDto dto = activity(WorkspaceActivityType.TASK_UPDATE_TOPIC, "topic-1", "topic-2");
        dto.setOldTopicDto(topic("Bug"));
        dto.setNewTopicDto(topic("Feature"));

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getOldValue()).isEqualTo("Bug");
        assertThat(view.getNewValue()).isEqualTo("Feature");
    }

    @Test
    void should_show_assignee_usernames() {
        WorkspaceActivityDto dto = activity(WorkspaceActivityType.TASK_CHANGE_ASSIGNEE, "account-1", "account-2");
        dto.setOldAssignedToAccount(account("ali"));
        dto.setNewAssignedToAccount(account("deniz"));

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getOldValue()).isEqualTo("ali");
        assertThat(view.getNewValue()).isEqualTo("deniz");
    }

    @Test
    void should_join_collaborator_usernames() {
        WorkspaceActivityDto dto = activity(WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST, null, null);
        dto.setOldCollaborators(List.of(account("ali")));
        dto.setNewCollaborators(List.of(account("ali"), account("deniz")));

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getOldValue()).isEqualTo("ali");
        assertThat(view.getNewValue()).isEqualTo("ali, deniz");
    }

    @Test
    void should_show_the_relation_type_and_the_related_task_title() {
        TaskRelationDto relation = new TaskRelationDto();
        relation.setRelationType(TaskRelationType.SUBTASK);
        TaskDto relatedTask = new TaskDto();
        relatedTask.setTitle("Child task");
        WorkspaceActivityDto dto = activity(WorkspaceActivityType.RELATION_INITIALIZED, null, "relation-1");
        dto.setNewTaskRelationDto(relation);
        dto.setRelatedTask(relatedTask);

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getOldValue()).isNull();
        assertThat(view.getNewValue()).isEqualTo("SUBTASK");
        assertThat(view.getSubject()).isEqualTo("Child task");
    }

    @Test
    void should_prefer_the_checklist_item_label_as_subject() {
        ChecklistItemDto item = new ChecklistItemDto();
        item.setLabel("Write tests");
        ChecklistDto checklist = new ChecklistDto();
        checklist.setTitle("Release");
        WorkspaceActivityDto dto = activity(WorkspaceActivityType.CHECKLIST_ITEM_LABEL_CHANGED, null, null);
        dto.setRelatedChecklistItem(item);
        dto.setRelatedChecklist(checklist);

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getSubject()).isEqualTo("Write tests");
    }

    @Test
    void should_use_the_checklist_title_board_title_media_name_or_account_as_subject() {
        ChecklistDto checklist = new ChecklistDto();
        checklist.setTitle("Release");
        TaskBoardDto board = new TaskBoardDto();
        board.setTitle("Sprint 1");
        MediaDto media = new MediaDto();
        media.setOriginalName("spec.pdf");
        WorkspaceActivityDto checklistActivity = activity(WorkspaceActivityType.CHECKLIST_INITIALIZED, null, null);
        checklistActivity.setRelatedChecklist(checklist);
        WorkspaceActivityDto boardActivity = activity(WorkspaceActivityType.TASK_BOARD_ENTRY_INIT, null, null);
        boardActivity.setTaskBoard(board);
        WorkspaceActivityDto mediaActivity = activity(WorkspaceActivityType.TASK_CHANGE_DUE_DATE, null, null);
        mediaActivity.setRelatedTaskMedia(media);
        WorkspaceActivityDto accountActivity = activity(WorkspaceActivityType.TASK_CHANGE_DUE_DATE, null, null);
        accountActivity.setRelatedAccount(account("deniz"));

        McpActivityView checklistView = mcpActivityViewConverter.activity(checklistActivity);
        McpActivityView boardView = mcpActivityViewConverter.activity(boardActivity);
        McpActivityView mediaView = mcpActivityViewConverter.activity(mediaActivity);
        McpActivityView accountView = mcpActivityViewConverter.activity(accountActivity);

        assertThat(checklistView.getSubject()).isEqualTo("Release");
        assertThat(boardView.getSubject()).isEqualTo("Sprint 1");
        assertThat(mediaView.getSubject()).isEqualTo("spec.pdf");
        assertThat(accountView.getSubject()).isEqualTo("deniz");
    }

    @Test
    void should_leave_the_type_and_dates_out_when_they_are_missing() {
        WorkspaceActivityDto dto = new WorkspaceActivityDto();

        McpActivityView view = mcpActivityViewConverter.activity(dto);

        assertThat(view.getType()).isNull();
        assertThat(view.getCreatedAt()).isNull();
        assertThat(view.getPerformedByUsername()).isNull();
    }

    private WorkspaceActivityDto activity(WorkspaceActivityType type, String oldState, String newState) {
        WorkspaceActivityDto dto = new WorkspaceActivityDto();
        dto.setWorkspaceActivityId("activity-1");
        dto.setType(type);
        dto.setGroupTitle("[ENG-1] Ship it");
        dto.setOldState(oldState);
        dto.setNewState(newState);
        return dto;
    }

    private ProjectWorkflowStatusDto status(String name) {
        ProjectWorkflowStatusDto dto = new ProjectWorkflowStatusDto();
        dto.setName(name);
        return dto;
    }

    private TopicDto topic(String name) {
        TopicDto dto = new TopicDto();
        dto.setName(name);
        return dto;
    }

    private PlainAccountProfileDto account(String username) {
        PlainAccountProfileDto dto = new PlainAccountProfileDto();
        dto.setUsername(username);
        return dto;
    }
}

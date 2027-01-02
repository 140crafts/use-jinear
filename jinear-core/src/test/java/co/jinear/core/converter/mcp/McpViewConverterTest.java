package co.jinear.core.converter.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.task.TaskReminderDto;
import co.jinear.core.model.dto.task.TaskReminderScheduleDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.calendar.CalendarEventSourceType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.mcp.view.McpCalendarEventView;
import co.jinear.core.model.mcp.view.McpChecklistView;
import co.jinear.core.model.mcp.view.McpCommentView;
import co.jinear.core.model.mcp.view.McpFileView;
import co.jinear.core.model.mcp.view.McpMemberView;
import co.jinear.core.model.mcp.view.McpNoteVersionView;
import co.jinear.core.model.mcp.view.McpProjectMemberView;
import co.jinear.core.model.mcp.view.McpTaskCustomFieldView;
import co.jinear.core.model.mcp.view.McpTaskDetailView;
import co.jinear.core.model.mcp.view.McpTaskReminderView;
import co.jinear.core.model.mcp.view.McpTaskView;
import co.jinear.core.model.mcp.view.McpWorkspaceMembershipView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class McpViewConverterTest extends BaseTest {

    private static final Date CREATED_DATE = Date.from(Instant.parse("2026-11-01T09:30:00Z"));

    private McpViewConverter mcpViewConverter;

    @BeforeEach
    void setUp() {
        mcpViewConverter = new McpViewConverter();
    }

    @Test
    void should_carry_the_type_size_and_creation_instant_of_a_file() {
        AccessibleMediaDto media = new AccessibleMediaDto();
        media.setContentType("application/pdf");
        media.setSize(20480L);
        MaterialDto material = material(MaterialType.FILE);
        material.setMedia(media);

        McpFileView view = mcpViewConverter.file(material);

        assertThat(view.getMaterialType()).isEqualTo("FILE");
        assertThat(view.getContentType()).isEqualTo("application/pdf");
        assertThat(view.getSize()).isEqualTo(20480L);
        assertThat(view.getCreatedAt()).isEqualTo("2026-11-01T09:30:00Z");
    }

    @Test
    void should_keep_only_the_creation_instant_of_a_folder() {
        MaterialDto material = material(MaterialType.FOLDER);

        McpFileView view = mcpViewConverter.file(material);

        assertThat(view.getContentType()).isNull();
        assertThat(view.getSize()).isNull();
        assertThat(view.getCreatedAt()).isEqualTo("2026-11-01T09:30:00Z");
    }

    @Test
    void should_carry_collaborators_relations_checklists_and_boards_in_the_task_detail() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setTaskCollaborators(Set.of(collaborator("a", "ali")));
        task.setRelatedIn(Set.of(relation("rel-1", "child-1", "Child task", "task-1")));
        task.setChecklists(Set.of(checklist()));
        task.setTaskBoardEntries(Set.of(boardEntry()));

        McpTaskDetailView view = mcpViewConverter.taskDetail(task);

        assertThat(view.getCollaborators()).singleElement()
                .satisfies(collaborator -> assertThat(collaborator.getUsername()).isEqualTo("ali"));
        assertThat(view.getRelations()).isEmpty();
        assertThat(view.getRelatedIn()).singleElement().satisfies(relation -> {
            assertThat(relation.getRelationType()).isEqualTo("SUBTASK");
            assertThat(relation.getTaskTitle()).isEqualTo("Child task");
            assertThat(relation.getRelatedTaskTitle()).isNull();
        });
        assertThat(view.getChecklists()).singleElement()
                .satisfies(checklist -> assertThat(checklist.getItems()).extracting("label").containsExactly("first", "second"));
        assertThat(view.getBoards()).singleElement().satisfies(board -> {
            assertThat(board.getTaskBoardEntryId()).isEqualTo("entry-1");
            assertThat(board.getTitle()).isEqualTo("Sprint 1");
        });
        assertThat(view.getCustomFieldsWithValues()).isEmpty();
    }

    @Test
    void should_carry_the_source_of_a_duplicated_task_in_the_task_detail() {
        ProjectDto project = new ProjectDto();
        project.setTag("ENG");
        RelatedTaskDto sourceTask = new RelatedTaskDto();
        sourceTask.setTaskId("task-source");
        sourceTask.setTitle("Plan the release");
        sourceTask.setProject(project);
        sourceTask.setProjectTagNo(42);
        TaskDto task = new TaskDto();
        task.setDuplicatedFromTask(sourceTask);

        McpTaskDetailView view = mcpViewConverter.taskDetail(task);

        assertThat(view.getDuplicatedFromTaskId()).isEqualTo("task-source");
        assertThat(view.getDuplicatedFromTaskReference()).isEqualTo("ENG-42");
        assertThat(view.getDuplicatedFromTaskTitle()).isEqualTo("Plan the release");
    }

    @Test
    void should_show_the_custom_fields_that_have_a_value_with_labels() {
        TaskDto task = new TaskDto();
        task.setCustomFieldsWithValues(List.of(
                fieldWithValues("size", TaskCustomFieldType.SELECT, optionValue("size-m", "M", "passive-1")),
                fieldWithValues("points", TaskCustomFieldType.NUMBER, numberValue("8.500000")),
                fieldWithValues("people", TaskCustomFieldType.MEMBER, memberValue("account-1", "ali"))));

        McpTaskDetailView view = mcpViewConverter.taskDetail(task);

        assertThat(view.getCustomFieldsWithValues())
                .extracting(McpTaskCustomFieldView::getFieldId, McpTaskCustomFieldView::getName, McpTaskCustomFieldView::getType)
                .containsExactly(tuple("size", "size", "SELECT"), tuple("points", "points", "NUMBER"), tuple("people", "people", "MEMBER"));
        assertThat(view.getCustomFieldsWithValues().get(0).getValues())
                .extracting("optionIdOrAccountId", "label", "optionDeleted")
                .containsExactly(tuple("size-m", "M", true));
        assertThat(view.getCustomFieldsWithValues().get(1).getValues())
                .extracting("optionIdOrAccountId", "label", "optionDeleted")
                .containsExactly(tuple(null, "8.5", false));
        assertThat(view.getCustomFieldsWithValues().get(2).getValues())
                .extracting("optionIdOrAccountId", "label")
                .containsExactly(tuple("account-1", "ali"));
    }

    @Test
    void should_carry_the_id_of_the_quoted_comment() {
        CommentDto quoted = new CommentDto();
        quoted.setCommentId("comment-1");
        CommentDto reply = new CommentDto();
        reply.setCommentId("comment-2");
        reply.setQuote(quoted);

        McpCommentView view = mcpViewConverter.comment(reply);

        assertThat(view.getQuoteCommentId()).isEqualTo("comment-1");
        assertThat(view.getAuthorUsername()).isNull();
        assertThat(view.getBody()).isNull();
    }

    @Test
    void should_publish_the_task_start_date_under_the_input_name() {
        TaskDto task = new TaskDto();
        task.setAssignedDate(ZonedDateTime.parse("2026-09-18T09:00:00Z"));

        McpTaskView view = mcpViewConverter.task(task);

        assertThat(view.getStartDate()).isEqualTo("2026-09-18T09:00:00Z");
        assertThat(view.getDueDate()).isNull();
    }

    @Test
    void should_build_the_task_reference_and_status_from_the_project_and_workflow_status() {
        ProjectDto project = new ProjectDto();
        project.setTag("ENG");
        ProjectWorkflowStatusDto workflowStatus = new ProjectWorkflowStatusDto();
        workflowStatus.setName("In progress");
        workflowStatus.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        TaskDto task = new TaskDto();
        task.setProject(project);
        task.setProjectTagNo(42);
        task.setWorkflowStatus(workflowStatus);

        McpTaskView view = mcpViewConverter.task(task);

        assertThat(view.getReference()).isEqualTo("ENG-42");
        assertThat(view.getWorkflowStatusName()).isEqualTo("In progress");
        assertThat(view.getWorkflowStateGroup()).isEqualTo("STARTED");
    }

    @Test
    void should_leave_the_task_reference_out_without_a_project_number() {
        ProjectDto project = new ProjectDto();
        project.setTag("ENG");
        TaskDto task = new TaskDto();
        task.setProject(project);

        McpTaskView view = mcpViewConverter.task(task);

        assertThat(view.getReference()).isNull();
        assertThat(view.getWorkflowStatusName()).isNull();
    }

    @Test
    void should_leave_the_email_and_the_membership_id_out_of_a_project_member() {
        AccountDto account = new AccountDto();
        account.setUsername("ali");
        account.setEmail("ali@example.com");
        ProjectMemberDto membership = new ProjectMemberDto();
        membership.setProjectMemberId("membership-1");
        membership.setProjectId("project-1");
        membership.setAccountId("account-1");
        membership.setRole(ProjectMemberRoleType.MEMBER);
        membership.setAccount(account);

        McpProjectMemberView view = mcpViewConverter.projectMember(membership);

        String viewJson = McpToolFixtures.JSON_MAPPER.writeValueAsString(view);
        assertThat(view.getUsername()).isEqualTo("ali");
        assertThat(viewJson).doesNotContain("ali@example.com").doesNotContain("membership-1");
    }

    @Test
    void should_leave_the_username_out_of_a_workspace_member_without_account() {
        WorkspaceMemberDto member = new WorkspaceMemberDto();
        member.setAccountId("account-1");
        member.setRole(WorkspaceAccountRoleType.MEMBER);

        McpMemberView view = mcpViewConverter.member(member);

        assertThat(view.getAccountId()).isEqualTo("account-1");
        assertThat(view.getRole()).isEqualTo("MEMBER");
        assertThat(view.getUsername()).isNull();
        assertThat(view.getEmail()).isNull();
    }

    @Test
    void should_keep_the_role_of_a_membership_without_workspace() {
        DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
        membership.setRole(WorkspaceAccountRoleType.GUEST);

        McpWorkspaceMembershipView view = mcpViewConverter.workspaceMembership(membership);

        assertThat(view.getRole()).isEqualTo("GUEST");
        assertThat(view.getWorkspaceId()).isNull();
    }

    @Test
    void should_return_an_empty_checklist_when_it_has_no_items() {
        ChecklistDto checklist = new ChecklistDto();
        checklist.setChecklistId("checklist-1");

        McpChecklistView view = mcpViewConverter.checklist(checklist);

        assertThat(view.getItems()).isEmpty();
    }

    @Test
    void should_name_an_assigned_date_reminder_start_date_with_its_repeat() {
        ReminderDto reminder = new ReminderDto();
        reminder.setRepeatType(RepeatType.WEEKLY);
        reminder.setRepeatEnd(ZonedDateTime.parse("2026-12-31T00:00:00Z"));
        reminder.setOwnerId("account-1");
        TaskReminderDto taskReminder = new TaskReminderDto();
        taskReminder.setTaskReminderId("task-reminder-1");
        taskReminder.setTaskId("task-1");
        taskReminder.setTaskReminderType(TaskReminderType.ASSIGNED_DATE);
        taskReminder.setReminder(reminder);
        TaskReminderScheduleDto schedule = new TaskReminderScheduleDto();
        schedule.setTaskReminder(taskReminder);
        schedule.setNextRemindDate(ZonedDateTime.parse("2026-12-01T08:00:00Z"));

        McpTaskReminderView view = mcpViewConverter.taskReminder(schedule);

        assertThat(view.getType()).isEqualTo("START_DATE");
        assertThat(view.getNextRemindAt()).isEqualTo("2026-12-01T08:00:00Z");
        assertThat(view.getRepeat()).isEqualTo("WEEKLY");
        assertThat(view.getRepeatUntil()).isEqualTo("2026-12-31T00:00:00Z");
        assertThat(view.getCreatedByAccountId()).isEqualTo("account-1");
    }

    @Test
    void should_keep_the_reminder_type_name_and_leave_the_repeat_out_without_reminder() {
        TaskReminderDto taskReminder = new TaskReminderDto();
        taskReminder.setTaskReminderType(TaskReminderType.DUE_DATE);
        TaskReminderScheduleDto schedule = new TaskReminderScheduleDto();
        schedule.setTaskReminder(taskReminder);

        McpTaskReminderView view = mcpViewConverter.taskReminder(schedule);

        assertThat(view.getType()).isEqualTo("DUE_DATE");
        assertThat(view.getNextRemindAt()).isNull();
        assertThat(view.getRepeat()).isNull();
        assertThat(view.getCreatedByAccountId()).isNull();
    }

    @Test
    void should_use_the_creation_instant_as_update_instant_of_a_version_never_updated() {
        RichTextVersionDto version = new RichTextVersionDto();
        version.setRichTextVersionId("version-1");
        version.setAccountId("account-1");
        version.setCreatedDate(CREATED_DATE);

        McpNoteVersionView view = mcpViewConverter.noteVersion(version);

        assertThat(view.getCreatedAt()).isEqualTo("2026-11-01T09:30:00Z");
        assertThat(view.getUpdatedAt()).isEqualTo("2026-11-01T09:30:00Z");
        assertThat(view.getEditorUsername()).isNull();
    }

    @Test
    void should_carry_the_related_task_id_of_a_calendar_event() {
        TaskDto relatedTask = new TaskDto();
        relatedTask.setTaskId("task-1");
        CalendarEventDto event = new CalendarEventDto();
        event.setCalendarEventId("event-1");
        event.setAssignedDate(ZonedDateTime.parse("2026-12-01T08:00:00Z"));
        event.setDueDate(ZonedDateTime.parse("2026-12-01T09:00:00Z"));
        event.setCalendarEventSourceType(CalendarEventSourceType.TASK);
        event.setRelatedTask(relatedTask);

        McpCalendarEventView view = mcpViewConverter.calendarEvent(event);

        assertThat(view.getStartsAt()).isEqualTo("2026-12-01T08:00:00Z");
        assertThat(view.getEndsAt()).isEqualTo("2026-12-01T09:00:00Z");
        assertThat(view.getSourceType()).isEqualTo("TASK");
        assertThat(view.getRelatedTaskId()).isEqualTo("task-1");
    }

    private MaterialDto material(MaterialType materialType) {
        MaterialDto material = new MaterialDto();
        material.setMaterialId("m1");
        material.setMaterialType(materialType);
        material.setCreatedDate(CREATED_DATE);
        return material;
    }

    private TaskCollaboratorDto collaborator(String accountId, String username) {
        PlainAccountProfileDto profile = new PlainAccountProfileDto();
        profile.setUsername(username);
        TaskCollaboratorDto dto = new TaskCollaboratorDto();
        dto.setAccountId(accountId);
        dto.setCollaborator(profile);
        return dto;
    }

    private TaskRelationDto relation(String relationId, String taskId, String taskTitle, String relatedTaskId) {
        RelatedTaskDto task = new RelatedTaskDto();
        task.setTitle(taskTitle);
        TaskRelationDto dto = new TaskRelationDto();
        dto.setTaskRelationId(relationId);
        dto.setTaskId(taskId);
        dto.setRelatedTaskId(relatedTaskId);
        dto.setRelationType(TaskRelationType.SUBTASK);
        dto.setTask(task);
        return dto;
    }

    private ChecklistDto checklist() {
        ChecklistDto dto = new ChecklistDto();
        dto.setChecklistId("checklist-1");
        dto.setTitle("Release");
        dto.setChecklistItems(Set.of(item("second", 2000L), item("first", 1000L)));
        return dto;
    }

    private ChecklistItemDto item(String label, long createdAt) {
        ChecklistItemDto dto = new ChecklistItemDto();
        dto.setChecklistItemId(label);
        dto.setLabel(label);
        dto.setIsChecked(Boolean.FALSE);
        dto.setCreatedDate(new Date(createdAt));
        return dto;
    }

    private PlainTaskBoardEntryDto boardEntry() {
        TaskBoardDto board = new TaskBoardDto();
        board.setTitle("Sprint 1");
        PlainTaskBoardEntryDto dto = new PlainTaskBoardEntryDto();
        dto.setTaskBoardEntryId("entry-1");
        dto.setTaskBoardId("board-1");
        dto.setOrder(0);
        dto.setTaskBoard(board);
        return dto;
    }

    private TaskCustomFieldWithValuesDto fieldWithValues(String fieldId, TaskCustomFieldType type, TaskCustomFieldValueDto... values) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setName(fieldId);
        field.setFieldType(type);
        TaskCustomFieldWithValuesDto fieldWithValues = new TaskCustomFieldWithValuesDto();
        fieldWithValues.setTaskCustomField(field);
        fieldWithValues.setValues(List.of(values));
        return fieldWithValues;
    }

    private TaskCustomFieldValueDto optionValue(String optionId, String label, String passiveId) {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId(optionId);
        option.setLabel(label);
        option.setPassiveId(passiveId);
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId(optionId);
        value.setOption(option);
        return value;
    }

    private TaskCustomFieldValueDto numberValue(String number) {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setNumberValue(new BigDecimal(number));
        return value;
    }

    private TaskCustomFieldValueDto memberValue(String accountId, String username) {
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setAccountId(accountId);
        account.setUsername(username);
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId(accountId);
        value.setAccount(account);
        return value;
    }
}

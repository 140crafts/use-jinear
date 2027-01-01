package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpMentionDescriptions;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTaskDetailView extends McpTaskView {

    @McpField("Task body as HTML, or null when the task has no body." + McpMentionDescriptions.READ_MENTION)
    private String description;

    @McpField("Accounts that collaborate on the task.")
    private List<McpTaskCollaboratorView> collaborators;

    @McpField("Relations where this task is taskId, for example the parent of a subtask or a task this one blocks.")
    private List<McpTaskRelationView> relations;

    @McpField("Relations where this task is relatedTaskId, for example its subtasks.")
    private List<McpTaskRelationView> relatedIn;

    @McpField("Id of the task that this task was duplicated from, or null. Also null when that task is deleted or hidden from the signed in account.")
    private String duplicatedFromTaskId;

    @McpField("Reference of duplicatedFromTaskId, for example ENG-42, or null.")
    private String duplicatedFromTaskReference;

    @McpField("Title of duplicatedFromTaskId, or null.")
    private String duplicatedFromTaskTitle;

    @McpField("Checklists of the task with their items.")
    private List<McpChecklistView> checklists;

    @McpField("Boards the task is on.")
    private List<McpTaskBoardEntryView> boards;

    @McpField("Custom fields that have a value on this task. get_context lists all the fields of the project.")
    private List<McpTaskCustomFieldView> customFieldsWithValues;
}

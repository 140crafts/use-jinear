package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpMentionDescriptions;
import co.jinear.core.model.mcp.schema.McpZonedDateTimeDeserializer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
public class McpCreateTaskInput extends McpWorkspaceScopedInput {

    @NotBlank
    @McpField(value = McpInputDescriptions.PROJECT_ID, hint = "Call list_projects to find it.")
    private String projectId;

    @NotBlank
    @McpField("One line summary of the work.")
    private String title;

    @McpField("Task body. Plain text or simple HTML." + McpMentionDescriptions.WRITE_MENTION_AND_NOTIFY)
    private String description;

    @McpField("Account id of the assignee, from list_project_members. The assignee must be a member of the task's project.")
    private String assignedTo;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("Instant the work should start.")
    private ZonedDateTime startDate;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("Instant the work is due.")
    private ZonedDateTime dueDate;

    @McpField("Label to apply, from list_topics on the project.")
    private String topicId;

    @McpField("Board to add the task to on creation.")
    private String boardId;

    @McpField("Task id of the parent task. The new task becomes its subtask. The parent must be in the same project.")
    private String parentTaskId;

    @McpField("Account ids of the collaborators, from list_project_members. Each collaborator must be a member of the task's project.")
    private List<String> collaboratorIds;

    @Valid
    @McpField("Values for the custom fields of the project, from get_context. Supply one entry for each field that has required true.")
    private List<McpCustomFieldValueInput> customFieldValues;

    @Valid
    @McpField("Checklists to add to the new task, in the order to show them.")
    private List<McpChecklistOfNewTaskInput> checklists;
}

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
public class McpUpdateTaskInput {

    @NotBlank
    @McpField(value = "Task id, from search_tasks, list_tasks or get_task.", hint = "Call search_tasks to find it.")
    private String taskId;

    @McpField("New one line summary.")
    private String title;

    @McpField("New task body. Plain text or simple HTML." + McpMentionDescriptions.WRITE_MENTION_AND_NOTIFY + " Keep the mentions that the body already has: they do not notify again.")
    private String description;

    @McpField("Account id of the new assignee, from list_project_members. The assignee must be a member of the task's project. Pass an empty string to unassign.")
    private String assignedTo;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("New start. Supply together with dueDate, since Jinear stores the pair.")
    private ZonedDateTime startDate;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("New due date. Supply together with startDate, since Jinear stores the pair.")
    private ZonedDateTime dueDate;

    @McpField("New topic id, from list_topics on the task's project. Pass an empty string to remove the topic.")
    private String topicId;

    @McpField("Account ids of the collaborators, from list_project_members. Each collaborator must be a member of the task's project. Replaces the whole list; pass an empty list to remove every collaborator.")
    private List<String> collaboratorIds;

    @Valid
    @McpField("Custom field values to change, from get_context. Each entry replaces the value of its field; an entry with only fieldId, or with an empty text or an empty id list, clears the field. Fields that are not in the list stay as they are.")
    private List<McpCustomFieldValueInput> customFieldValues;
}

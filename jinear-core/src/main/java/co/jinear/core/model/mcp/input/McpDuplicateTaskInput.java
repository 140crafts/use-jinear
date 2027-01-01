package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpDuplicateTaskInput {

    @NotBlank
    @McpField(value = "Id of the task to copy, from search_tasks, list_tasks or get_task.", hint = "Call search_tasks to find it.")
    private String taskId;
}

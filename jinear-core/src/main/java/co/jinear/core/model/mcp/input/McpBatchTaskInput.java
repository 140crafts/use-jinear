package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class McpBatchTaskInput extends McpWorkspaceScopedInput {

    @NotEmpty
    @Size(max = McpInputDescriptions.BATCH_TASK_MAX_COUNT)
    @McpField(value = "Ids of the tasks to change, from list_tasks or search_tasks. All of them must be in the given workspace. Up to "
                      + McpInputDescriptions.BATCH_TASK_MAX_COUNT + ".",
            hint = "Call list_tasks or search_tasks to find them.")
    private List<@NotBlank String> taskIds;
}

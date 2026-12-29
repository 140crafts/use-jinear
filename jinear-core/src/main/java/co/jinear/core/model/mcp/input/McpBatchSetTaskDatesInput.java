package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class McpBatchSetTaskDatesInput extends McpWorkspaceScopedInput {

    @NotEmpty
    @Size(max = McpInputDescriptions.BATCH_TASK_MAX_COUNT)
    @McpField("One entry for each task to change, with its own dates. All tasks must be in the given workspace, and each task can be in the list only once. Up to "
              + McpInputDescriptions.BATCH_TASK_MAX_COUNT + ".")
    private List<@Valid @NotNull McpTaskDatesInput> tasks;
}

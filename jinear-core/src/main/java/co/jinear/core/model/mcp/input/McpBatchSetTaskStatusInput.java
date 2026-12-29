package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpBatchSetTaskStatusInput extends McpBatchTaskInput {

    @NotBlank
    @McpField(value = "Status id for every task, from list_workflow_statuses for the project of the tasks.",
            hint = "Call list_workflow_statuses to find it.")
    private String workflowStatusId;
}

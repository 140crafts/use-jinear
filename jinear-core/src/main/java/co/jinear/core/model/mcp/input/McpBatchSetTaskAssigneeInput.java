package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpBatchSetTaskAssigneeInput extends McpBatchTaskInput {

    @NotNull
    @McpField(value = "Account id of the assignee for every task, from list_project_members. The assignee must be a member of the project of each task. Pass an empty string to unassign every task.",
            hint = "Call list_project_members to find it, or pass an empty string to unassign.")
    private String assignedTo;
}

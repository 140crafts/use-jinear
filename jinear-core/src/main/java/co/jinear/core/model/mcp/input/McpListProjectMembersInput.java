package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpListProjectMembersInput extends McpWorkspaceScopedInput {

    @McpField("Project id, for example the projectId of a task from get_task. Leave it out to list the members of every project the signed in account is in.")
    private String projectId;

    @McpField(value = McpInputDescriptions.PAGE, minimum = 0)
    private Integer page;
}

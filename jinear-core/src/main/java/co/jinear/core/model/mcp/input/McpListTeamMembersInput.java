package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpListTeamMembersInput extends McpWorkspaceScopedInput {

    @McpField("Team id, for example the teamId of a task from get_task. Leave it out to list the members of every team the signed in account is in.")
    private String teamId;

    @McpField(value = McpInputDescriptions.PAGE, minimum = 0)
    private Integer page;
}

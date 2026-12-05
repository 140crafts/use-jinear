package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTeamMemberView implements McpToolPayload {

    @McpField("Team this membership belongs to.")
    private String teamId;

    @McpField("Account id. The assignee and the collaborators of a task in this team take this value.")
    private String accountId;

    @McpField("Account handle.")
    private String username;

    @McpField("Role in the team: ADMIN, MEMBER or GUEST.")
    private String role;
}

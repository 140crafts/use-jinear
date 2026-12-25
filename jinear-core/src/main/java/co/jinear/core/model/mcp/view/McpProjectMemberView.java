package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpProjectMemberView implements McpToolPayload {

    @McpField("Project this membership belongs to.")
    private String projectId;

    @McpField("Account id. The assignee and the collaborators of a task in this project take this value.")
    private String accountId;

    @McpField("Account handle.")
    private String username;

    @McpField("Role in the project: ADMIN, MEMBER or GUEST.")
    private String role;
}

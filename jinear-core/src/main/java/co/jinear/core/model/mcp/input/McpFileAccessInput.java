package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpFileAccessInput extends McpFileOrFolderInput {

    @NotBlank
    @McpField(value = "Account id of a workspace member, from list_workspace_members.", hint = "Call list_workspace_members to find it.")
    private String accountId;
}

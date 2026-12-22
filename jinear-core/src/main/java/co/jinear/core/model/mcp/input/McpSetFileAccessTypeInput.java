package co.jinear.core.model.mcp.input;

import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpSetFileAccessTypeInput extends McpFileOrFolderInput {

    @NotNull
    @McpField("Who can reach the item. OWNER_ONLY: only its owner. WORKSPACE_MEMBERS: every workspace member. "
              + "ANYONE_WITH_LINK: everyone who has the link (needs a PRO workspace). GRAINED: the owner and the "
              + "accounts on its access list (add_file_access).")
    private MaterialAccessType accessType;
}

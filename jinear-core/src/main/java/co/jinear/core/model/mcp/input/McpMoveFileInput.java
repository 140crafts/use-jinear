package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpMoveFileInput extends McpFileOrFolderInput {

    @McpField("Target folder, a FOLDER materialId from list_files in the same workspace. Leave it out to move the item "
              + "to the root of the workspace. A folder cannot go into itself or into a folder inside it.")
    private String parentFolderId;
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpFileOrFolderInput {

    @NotBlank
    @McpField(value = "File or folder id, the materialId from list_files or search_files.", hint = "Call list_files to find it.")
    private String materialId;
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpRenameFileInput extends McpFileOrFolderInput {

    @NotBlank
    @McpField("New name. For a file, keep the extension, for example report-final.pdf.")
    private String name;
}

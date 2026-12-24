package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpCompleteFileUploadInput extends McpWorkspaceScopedInput {

    @NotBlank
    @McpField("File id, the materialId from start_file_upload.")
    private String materialId;
}

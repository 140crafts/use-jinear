package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpProjectScopedInput {

    @NotBlank
    @McpField(value = McpInputDescriptions.PROJECT_ID, hint = "Call list_projects to find it.")
    private String projectId;
}

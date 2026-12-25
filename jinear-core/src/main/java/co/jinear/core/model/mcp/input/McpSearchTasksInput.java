package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class McpSearchTasksInput extends McpWorkspaceScopedInput {

    @NotBlank
    @McpField("Keywords to find in task titles and bodies. Every word must appear as a whole word or as the start of a word.")
    private String query;

    @McpField("Restrict the search to these projects. Omit to search the whole workspace.")
    private List<String> projectIds;

    @McpField(value = McpInputDescriptions.PAGE, minimum = 0)
    private Integer page;
}

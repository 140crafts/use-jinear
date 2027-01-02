package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class McpChecklistOfNewTaskInput {

    @NotBlank
    @Size(max = 255)
    @McpField("Checklist title, up to 255 characters.")
    private String title;

    @McpField("Texts of the items, in the order to show them. Every item starts unchecked.")
    private List<@NotBlank String> itemLabels;
}

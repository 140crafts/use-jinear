package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpContextCustomFieldOptionView {

    @McpField("Option id, the value customFieldValues takes in optionIds.")
    private String optionId;

    @McpField("Display label.")
    private String label;
}

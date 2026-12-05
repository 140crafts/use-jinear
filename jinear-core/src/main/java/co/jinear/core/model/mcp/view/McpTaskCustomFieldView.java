package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTaskCustomFieldView implements McpToolPayload {

    @McpField("Custom field id, the value update_task takes as fieldId in customFieldValues.")
    private String fieldId;

    @McpField("Display name of the field.")
    private String name;

    @McpField("TEXT, NUMBER, SELECT, MEMBER, DATE or CHECKBOX.")
    private String type;

    @McpField("Values of the field on this task. SELECT and MEMBER fields can have more than one.")
    private List<McpTaskCustomFieldValueView> values;
}

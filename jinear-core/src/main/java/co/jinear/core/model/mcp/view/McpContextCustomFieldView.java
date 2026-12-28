package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpContextCustomFieldView {

    @McpField("Custom field id, the value create_task and update_task take as fieldId in customFieldValues.")
    private String fieldId;

    @McpField("Display name.")
    private String name;

    @McpField("TEXT, NUMBER, SELECT, MEMBER, DATE or CHECKBOX. It tells which value to send: text, number, optionIds, accountIds, date or checked.")
    private String type;

    @McpField("True when create_task must get a value for this field, and the value cannot be cleared.")
    private Boolean required;

    @McpField("True when a SELECT or MEMBER field takes more than one id.")
    private Boolean allowMultipleValues;

    @McpField("Highest number of decimals a NUMBER field takes. Null for the other types.")
    private Integer maxDecimalPlaces;

    @McpField("True for a field of the whole workspace, false for a field of this project only.")
    private Boolean workspaceField;

    @McpField("Options of a SELECT field that can be picked, in display order. Deleted options are not in the list. Empty for the other types.")
    private List<McpContextCustomFieldOptionView> activeOptions;
}

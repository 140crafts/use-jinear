package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTaskCustomFieldValueView implements McpToolPayload {

    @McpField("Option id for a SELECT field, account id for a MEMBER field, otherwise null.")
    private String optionIdOrAccountId;

    @McpField("The value as text: the option label, the username, the text, the number, the date as YYYY-MM-DD, or true or false.")
    private String label;

    @McpField("True when the option was deleted from the field. The task keeps the value, but the option cannot be picked again.")
    private Boolean optionDeleted;
}

package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpFileAccessView implements McpToolPayload {

    @McpField("Access entry id.")
    private String materialAccessId;

    @McpField("File or folder the entry belongs to.")
    private String materialId;

    @McpField("Account that has access.")
    private String accountId;

    @McpField("Handle of that account.")
    private String username;

    @McpField("ISO 8601 instant the access was given.")
    private String createdAt;
}

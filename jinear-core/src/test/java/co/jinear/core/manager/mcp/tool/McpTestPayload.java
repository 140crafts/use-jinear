package co.jinear.core.manager.mcp.tool;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.view.McpToolPayload;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTestPayload implements McpToolPayload {

    @McpField("Account the call ran as.")
    private String accountId;

    @McpField("What the stub tool answered.")
    private String result;

    public static McpTestPayload result(String result) {
        McpTestPayload payload = new McpTestPayload();
        payload.setResult(result);
        return payload;
    }

    public static McpTestPayload forAccount(String accountId) {
        McpTestPayload payload = new McpTestPayload();
        payload.setAccountId(accountId);
        return payload;
    }
}

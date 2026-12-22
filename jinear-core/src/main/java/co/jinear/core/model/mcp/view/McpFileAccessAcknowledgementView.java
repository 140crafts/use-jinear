package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpFileAccessAcknowledgementView implements McpToolPayload {

    @McpField("File or folder the operation applied to.")
    private String materialId;

    @McpField("Account the operation applied to.")
    private String accountId;

    @McpField("True when the operation completed.")
    private Boolean ok;

    public static McpFileAccessAcknowledgementView of(String materialId, String accountId) {
        McpFileAccessAcknowledgementView view = new McpFileAccessAcknowledgementView();
        view.setMaterialId(materialId);
        view.setAccountId(accountId);
        view.setOk(Boolean.TRUE);
        return view;
    }
}

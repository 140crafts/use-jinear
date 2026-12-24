package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpFileDeleteAcknowledgementView implements McpToolPayload {

    @McpField("The file or folder that was deleted.")
    private String materialId;

    @McpField("True when the operation completed.")
    private Boolean ok;

    public static McpFileDeleteAcknowledgementView of(String materialId) {
        McpFileDeleteAcknowledgementView view = new McpFileDeleteAcknowledgementView();
        view.setMaterialId(materialId);
        view.setOk(Boolean.TRUE);
        return view;
    }
}

package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpFileAcknowledgementView implements McpToolPayload {

    @McpField("Id of the stored file.")
    private String materialId;

    @McpField("Workspace the file is stored in.")
    private String workspaceId;

    @McpField("File name as stored.")
    private String name;

    @McpField("Containing folder, or null at the root.")
    private String parentMaterialId;

    @McpField("Who can reach the file.")
    private String accessType;

    @McpField("MIME type of the file.")
    private String contentType;

    @McpField("File size in bytes.")
    private Long size;

    @McpField("Absolute Jinear URL that downloads the file for a reader who can see it.")
    private String url;

    @McpField("True when the operation completed.")
    private Boolean ok;
}

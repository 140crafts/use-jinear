package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpFileUploadView implements McpToolPayload {

    @McpField("Workspace the file will be stored in.")
    private String workspaceId;

    @McpField("Id of the pending file. Pass it to complete_file_upload after the upload.")
    private String materialId;

    @McpField("Presigned storage URL that accepts the file bytes as the request body, with no Jinear credentials.")
    private String uploadUrl;

    @McpField("HTTP method of the upload request.")
    private String uploadMethod;

    @McpField("Headers the upload request must send with exactly these values. The signature covers them.")
    private List<McpHttpHeaderView> uploadHeaders;

    @McpField("Time after which uploadUrl stops accepting the upload, ISO 8601 in UTC.")
    private String expiresAt;

    public static McpFileUploadView of(String workspaceId, String materialId, String uploadUrl, String uploadMethod,
                                       List<McpHttpHeaderView> uploadHeaders, String expiresAt) {
        McpFileUploadView view = new McpFileUploadView();
        view.setWorkspaceId(workspaceId);
        view.setMaterialId(materialId);
        view.setUploadUrl(uploadUrl);
        view.setUploadMethod(uploadMethod);
        view.setUploadHeaders(uploadHeaders);
        view.setExpiresAt(expiresAt);
        return view;
    }
}

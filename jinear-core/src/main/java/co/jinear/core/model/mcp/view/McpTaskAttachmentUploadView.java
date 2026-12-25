package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTaskAttachmentUploadView implements McpToolPayload {

    @McpField("The task the file will be attached to.")
    private String taskId;

    @McpField("Id of the pending attachment. Pass it to complete_task_attachment_upload after the upload.")
    private String mediaId;

    @McpField("Presigned storage URL that accepts the file bytes as the request body, with no Jinear credentials.")
    private String uploadUrl;

    @McpField("HTTP method of the upload request.")
    private String uploadMethod;

    @McpField("Headers the upload request must send with exactly these values. The signature covers them.")
    private List<McpHttpHeaderView> uploadHeaders;

    @McpField("Time after which uploadUrl stops accepting the upload, ISO 8601 in UTC.")
    private String expiresAt;

    public static McpTaskAttachmentUploadView of(String taskId, String mediaId, String uploadUrl, String uploadMethod,
                                                 List<McpHttpHeaderView> uploadHeaders, String expiresAt) {
        McpTaskAttachmentUploadView view = new McpTaskAttachmentUploadView();
        view.setTaskId(taskId);
        view.setMediaId(mediaId);
        view.setUploadUrl(uploadUrl);
        view.setUploadMethod(uploadMethod);
        view.setUploadHeaders(uploadHeaders);
        view.setExpiresAt(expiresAt);
        return view;
    }
}

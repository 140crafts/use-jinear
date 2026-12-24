package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.converter.mcp.McpFileContentTypeConverter;
import co.jinear.core.converter.mcp.McpPresignedUploadConverter;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.model.dto.material.WaitingForUploadMaterialResultDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpStartFileUploadInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpFileUploadView;
import co.jinear.core.model.mcp.view.McpHttpHeaderView;
import co.jinear.core.model.request.material.MaterialInitializeFileUploadRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StartFileUploadTool implements McpTool {

    private static final String BINARY_CONTENT_TYPE = "application/octet-stream";

    private final MaterialOperationManager materialOperationManager;
    private final McpFileContentTypeConverter mcpFileContentTypeConverter;
    private final McpPresignedUploadConverter mcpPresignedUploadConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("start_file_upload")
                .title("Start a file upload to the workspace files")
                .description("Starts a direct upload of a file of any size or type, such as an image, a PDF or a video, "
                             + "to a workspace's file storage, the same place list_files reads. Returns a presigned "
                             + "uploadUrl, the HTTP method and the headers that the upload request needs, and a "
                             + "materialId. The file bytes go straight to storage, not through this connection. The file "
                             + "is ready when complete_file_upload is called with the materialId after the upload. "
                             + "Needs free workspace storage for size.")
                .input(McpSchemaGenerator.forInput(McpStartFileUploadInput.class))
                .output(McpSchemaGenerator.forType(McpFileUploadView.class))
                .write()
                .scopes(OauthScope.FILES_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpStartFileUploadInput input = args.bind(McpStartFileUploadInput.class);
        context.setWorkspaceId(input.getWorkspaceId());
        String contentType = mcpFileContentTypeConverter.declaredOrGuessedContentType(input.getContentType(), input.getFileName(), BINARY_CONTENT_TYPE);
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName(input.getFileName());
        request.setContentType(contentType);
        request.setFileSize(input.getSize());
        request.setParentMaterialId(input.getParentFolderId());
        if (Objects.nonNull(input.getAccessType())) {
            request.setMaterialAccessType(input.getAccessType());
        }
        WaitingForUploadMaterialResultDto waitingMaterial = materialOperationManager.initializeFileUpload(request, input.getWorkspaceId())
                .getWaitingForUploadMaterialResultDto();
        List<McpHttpHeaderView> uploadHeaders = mcpPresignedUploadConverter.signedUploadHeaders(contentType, input.getSize());
        String expiresAt = mcpPresignedUploadConverter.uploadWindowExpiresAtInUtc(waitingMaterial.getUploadWindowExpiresAt());
        return McpToolResult.of(McpFileUploadView.of(input.getWorkspaceId(), waitingMaterial.getMaterialId(),
                waitingMaterial.getPresignedUrl(), HttpMethod.PUT.name(), uploadHeaders, expiresAt));
    }
}

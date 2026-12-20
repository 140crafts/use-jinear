package co.jinear.core.manager.mcp.tool.file;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpFileContentTypeConverter;
import co.jinear.core.converter.mcp.McpPresignedUploadConverter;
import co.jinear.core.manager.material.MaterialOperationManager;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.model.dto.material.WaitingForUploadMaterialResultDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpFileUploadView;
import co.jinear.core.model.mcp.view.McpHttpHeaderView;
import co.jinear.core.model.request.material.MaterialInitializeFileUploadRequest;
import co.jinear.core.model.response.material.MaterialInitializeFileUploadResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StartFileUploadToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";
    private static final String MEDIA_ID = "media-1";
    private static final String PRESIGNED_URL = "https://files.jinear.co/private/material-1/report.pdf?X-Amz-Signature=abc";
    private static final ZonedDateTime UPLOAD_WINDOW_EXPIRES_AT = ZonedDateTime.of(2026, 12, 20, 12, 30, 0, 0, ZoneId.of("Europe/Istanbul"));

    @Mock
    private MaterialOperationManager materialOperationManager;

    private StartFileUploadTool startFileUploadTool;

    @BeforeEach
    void setUp() {
        startFileUploadTool = new StartFileUploadTool(materialOperationManager, new McpFileContentTypeConverter(), new McpPresignedUploadConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_files_write_scope() {
        McpToolDefinition definition = startFileUploadTool.definition();

        assertThat(definition.getName()).isEqualTo("start_file_upload");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.FILES_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getInputSchema().getRequired()).containsExactlyInAnyOrder("workspaceId", "fileName", "size");
    }

    @Test
    void should_return_the_presigned_url_with_the_signed_headers_and_the_expiry_in_utc() {
        uploadUrlIsGiven();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","fileName":"report.pdf","size":2048}
                """);

        McpToolResult result = startFileUploadTool.call(context, arguments);

        MaterialInitializeFileUploadRequest request = requested();
        assertThat(request.getName()).isEqualTo("report.pdf");
        assertThat(request.getContentType()).isEqualTo("application/pdf");
        assertThat(request.getFileSize()).isEqualTo(2048L);
        assertThat(request.getParentMaterialId()).isNull();
        assertThat(request.getMaterialAccessType()).isEqualTo(MaterialAccessType.OWNER_ONLY);
        McpFileUploadView view = (McpFileUploadView) result.getStructuredContent();
        assertThat(result.isError()).isFalse();
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(view.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(view.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(view.getUploadUrl()).isEqualTo(PRESIGNED_URL);
        assertThat(view.getUploadMethod()).isEqualTo("PUT");
        assertThat(view.getUploadHeaders())
                .extracting(McpHttpHeaderView::getName, McpHttpHeaderView::getValue)
                .containsExactly(tuple("Content-Type", "application/pdf"), tuple("Content-Length", "2048"));
        assertThat(view.getExpiresAt()).isEqualTo("2026-12-20T09:30:00Z");
    }

    @Test
    void should_pass_the_folder_the_access_type_and_the_explicit_content_type() {
        uploadUrlIsGiven();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","fileName":"clip.bin","contentType":"video/webm","size":10,
                 "parentFolderId":"folder-1","accessType":"WORKSPACE_MEMBERS"}
                """);

        McpToolResult result = startFileUploadTool.call(context, arguments);

        MaterialInitializeFileUploadRequest request = requested();
        assertThat(request.getContentType()).isEqualTo("video/webm");
        assertThat(request.getParentMaterialId()).isEqualTo("folder-1");
        assertThat(request.getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
        McpFileUploadView view = (McpFileUploadView) result.getStructuredContent();
        assertThat(view.getUploadHeaders().getFirst().getValue()).isEqualTo("video/webm");
    }

    @Test
    void should_fall_back_to_a_generic_binary_type_for_an_unknown_extension() {
        uploadUrlIsGiven();
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","fileName":"blob.jinearunknown","size":3}
                """);

        startFileUploadTool.call(context, arguments);

        assertThat(requested().getContentType()).isEqualTo("application/octet-stream");
    }

    @Test
    void should_throw_mcp_tool_exception_when_size_is_zero() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","fileName":"report.pdf","size":0}
                """);

        assertThatThrownBy(() -> startFileUploadTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("size");
                });

        verifyNoInteractions(materialOperationManager);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"fileName":"report.pdf","size":10}
                """);

        assertThatThrownBy(() -> startFileUploadTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(materialOperationManager);
    }

    private void uploadUrlIsGiven() {
        WaitingMediaResultDto waitingMedia = WaitingMediaResultDto.builder()
                .mediaId(MEDIA_ID)
                .presignedUrl(PRESIGNED_URL)
                .uploadWindowExpiresAt(UPLOAD_WINDOW_EXPIRES_AT)
                .build();
        MaterialInitializeFileUploadResponse response = new MaterialInitializeFileUploadResponse();
        response.setWaitingForUploadMaterialResultDto(new WaitingForUploadMaterialResultDto(MATERIAL_ID, waitingMedia));
        when(materialOperationManager.initializeFileUpload(any(MaterialInitializeFileUploadRequest.class), eq(WORKSPACE_ID))).thenReturn(response);
    }

    private MaterialInitializeFileUploadRequest requested() {
        ArgumentCaptor<MaterialInitializeFileUploadRequest> requestCaptor = ArgumentCaptor.forClass(MaterialInitializeFileUploadRequest.class);
        verify(materialOperationManager).initializeFileUpload(requestCaptor.capture(), eq(WORKSPACE_ID));
        return requestCaptor.getValue();
    }
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpStartTaskAttachmentUploadInput {

    @NotBlank
    @McpField(McpInputDescriptions.TASK_ID)
    private String taskId;

    @NotBlank
    @McpField("File name with its extension, for example report.pdf or screenshot.png.")
    private String fileName;

    @McpField("MIME type, for example application/pdf or image/png. Guessed from fileName when omitted.")
    private String contentType;

    @NotNull
    @Positive
    @McpField(value = "Exact file size in bytes. The upload must send exactly this many bytes.", minimum = 1)
    private Long size;
}

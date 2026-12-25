package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpAddTaskAttachmentInput {

    @NotBlank
    @McpField(McpInputDescriptions.TASK_ID)
    private String taskId;

    @NotBlank
    @McpField("File name with its extension, for example notes.md or data.csv.")
    private String fileName;

    @McpField("MIME type, for example text/markdown or text/csv. Guessed from fileName when omitted.")
    private String contentType;

    @NotNull
    @McpField(value = "File content as plain text, stored as UTF-8.",
            hint = "For a binary file such as an image, a PDF or a video, call start_task_attachment_upload instead.")
    private String text;
}

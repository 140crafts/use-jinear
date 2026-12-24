package co.jinear.core.model.mcp.input;

import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpStartFileUploadInput extends McpWorkspaceScopedInput {

    @NotBlank
    @McpField("File name with its extension, for example report.pdf or screenshot.png.")
    private String fileName;

    @McpField("MIME type, for example application/pdf or image/png. Guessed from fileName when omitted.")
    private String contentType;

    @NotNull
    @Positive
    @McpField(value = "Exact file size in bytes. The upload must send exactly this many bytes.", minimum = 1)
    private Long size;

    @McpField("Folder to put the file in, a FOLDER materialId from list_files. Omit for the root of the workspace.")
    private String parentFolderId;

    @McpField("Who can reach the file. OWNER_ONLY (only the signed in account) when left out. WORKSPACE_MEMBERS shares it "
              + "with the workspace, ANYONE_WITH_LINK with everyone who has the link (needs a PRO workspace). GRAINED "
              + "starts with only the signed in account; add others with add_file_access.")
    private MaterialAccessType accessType;
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpMentionDescriptions;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpAddTaskCommentInput {

    @NotBlank
    @McpField(McpInputDescriptions.TASK_ID)
    private String taskId;

    @NotBlank
    @McpField("Comment body. Plain text or simple HTML." + McpMentionDescriptions.WRITE_MENTION_AND_NOTIFY)
    private String comment;

    @McpField("Id of a comment on the same task, if this is a reply.")
    private String quoteCommentId;
}

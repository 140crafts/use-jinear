package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpMentionDescriptions;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpNoteDetailView extends McpNoteView {

    @McpField("Note body as HTML, or null when the note has no body." + McpMentionDescriptions.READ_MENTION)
    private String body;
}

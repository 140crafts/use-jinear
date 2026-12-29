package co.jinear.core.model.mcp.view;

import co.jinear.core.model.mcp.schema.McpField;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.ALWAYS)
public class McpTaskBatchAcknowledgementView implements McpToolPayload {

    @McpField("Number of tasks in the call. Each of them has the new value now, including a task that had it before.")
    private Integer taskCount;

    @McpField("True when the operation completed.")
    private Boolean ok;

    public static McpTaskBatchAcknowledgementView of(int taskCount) {
        McpTaskBatchAcknowledgementView view = new McpTaskBatchAcknowledgementView();
        view.setTaskCount(taskCount);
        view.setOk(Boolean.TRUE);
        return view;
    }
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class McpBatchSetTaskTopicInput extends McpBatchTaskInput {

    @NotNull
    @McpField(value = "Topic id for every task, from list_topics on the project of the tasks. Pass an empty string to remove the topic from every task.",
            hint = "Call list_topics to find it, or pass an empty string to remove the topic.")
    private String topicId;
}

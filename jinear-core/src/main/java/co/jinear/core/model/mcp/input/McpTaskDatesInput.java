package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpZonedDateTimeDeserializer;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.time.ZonedDateTime;

@Getter
@Setter
public class McpTaskDatesInput {

    @NotBlank
    @McpField(McpInputDescriptions.TASK_ID)
    private String taskId;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("New start. Supply together with dueDate, since Jinear stores the pair. Pass an empty string for no start date.")
    private ZonedDateTime startDate;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("New due date. Supply together with startDate, since Jinear stores the pair. Pass an empty string for no due date.")
    private ZonedDateTime dueDate;
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpZonedDateTimeDeserializer;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
public class McpListCalendarEventsInput extends McpWorkspaceScopedInput {

    @NotNull
    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField(value = "Start of the window.", hint = "For example 2026-08-29 or 2026-08-29T14:00:00Z.")
    private ZonedDateTime from;

    @NotNull
    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField(value = "End of the window.", hint = "For example 2026-08-29 or 2026-08-29T14:00:00Z.")
    private ZonedDateTime to;

    @McpField("Restrict to the calendars of these projects.")
    private List<String> projectIds;

    @McpField("Restrict to these calendars.")
    private List<String> calendarIds;

    @McpField("Restrict dated tasks to those that carry every one of these account ids as a collaborator, from list_workspace_members. Events synced from Google Calendar are not affected.")
    private List<String> collaboratorIds;
}

package co.jinear.core.model.mcp.input;

import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.mcp.schema.McpField;
import co.jinear.core.model.mcp.schema.McpZonedDateTimeDeserializer;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
public class McpListTasksInput extends McpWorkspaceScopedInput {

    @McpField("Restrict to these projects, from list_projects. Leave out for every active project of the account; the tasks of an archived project come only when its id is given here.")
    private List<String> projectIds;

    @McpField("Leave out the tasks of these projects.")
    private List<String> excludingProjectIds;

    @McpField("Restrict to tasks on these boards, from list_task_boards.")
    private List<String> taskBoardIds;

    @McpField("Restrict to tasks labelled with these topics, from list_topics.")
    private List<String> topicIds;

    @McpField("Restrict to tasks created by these account ids, from list_workspace_members.")
    private List<String> ownerIds;

    @McpField("Restrict to tasks assigned to these account ids, from list_workspace_members.")
    private List<String> assigneeIds;

    @McpField("Restrict to tasks that carry every one of these account ids as a collaborator, from list_workspace_members.")
    private List<String> collaboratorIds;

    @McpField("Restrict to these status ids, from list_workflow_statuses.")
    private List<String> workflowStatusIds;

    @McpField("Restrict by state group.")
    private List<ProjectWorkflowStateGroup> stateGroups;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("Only tasks whose dates fall on or after this instant.")
    private ZonedDateTime from;

    @JsonDeserialize(using = McpZonedDateTimeDeserializer.class)
    @McpField("Only tasks whose dates fall on or before this instant.")
    private ZonedDateTime to;

    @McpField("Restrict by custom fields. A task must match every entry. A field that belongs to one project needs exactly that project in projectIds; a workspace field works for all projects.")
    private List<McpCustomFieldFilterInput> customFieldFilters;

    @McpField("Order of the results. IDATE_DESC (newest first) when left out. ASSIGNED_DATE sorts by the assigned date. "
              + "TASK_BOARD_ORDER is the order on the board and needs exactly one id in taskBoardIds.")
    private FilterSort sort;

    @McpField(value = McpInputDescriptions.PAGE, minimum = 0)
    private Integer page;

    @McpField(value = McpInputDescriptions.PAGE_SIZE, minimum = 1)
    private Integer pageSize;
}

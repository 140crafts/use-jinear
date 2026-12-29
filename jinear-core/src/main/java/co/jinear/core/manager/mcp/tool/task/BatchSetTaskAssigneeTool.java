package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskBatchUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpBatchSetTaskAssigneeInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskBatchAcknowledgementView;
import co.jinear.core.model.request.task.TaskBatchAssigneeUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class BatchSetTaskAssigneeTool implements McpTool {

    private final TaskBatchUpdateManager taskBatchUpdateManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("batch_set_task_assignee")
                .title("Assign or unassign many tasks")
                .description("Assigns many tasks to one person with one call, or unassigns all of them. "
                             + "Suited to two or more tasks that get the same assignee; update_task changes one task. "
                             + "The tasks can be in different projects of the workspace. "
                             + "If one of the tasks is refused, no task changes. "
                             + "A person who follows more than one of the tasks gets one summary message.")
                .input(McpSchemaGenerator.forInput(McpBatchSetTaskAssigneeInput.class))
                .output(McpSchemaGenerator.forType(McpTaskBatchAcknowledgementView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpBatchSetTaskAssigneeInput input = args.bind(McpBatchSetTaskAssigneeInput.class);
        TaskBatchAssigneeUpdateRequest request = new TaskBatchAssigneeUpdateRequest();
        request.setWorkspaceId(input.getWorkspaceId());
        request.setTaskIds(input.getTaskIds());
        request.setAssigneeId(StringUtils.trimToNull(input.getAssignedTo()));
        context.setWorkspaceId(input.getWorkspaceId());
        taskBatchUpdateManager.updateAssigneeOfEachTask(request);
        return McpToolResult.of(McpTaskBatchAcknowledgementView.of(Set.copyOf(input.getTaskIds()).size()));
    }
}

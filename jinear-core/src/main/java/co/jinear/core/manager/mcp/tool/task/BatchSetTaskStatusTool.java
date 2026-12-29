package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskBatchUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpBatchSetTaskStatusInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskBatchAcknowledgementView;
import co.jinear.core.model.request.task.TaskBatchWorkflowStatusUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class BatchSetTaskStatusTool implements McpTool {

    private final TaskBatchUpdateManager taskBatchUpdateManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("batch_set_task_status")
                .title("Move many tasks to a workflow status")
                .description("Moves many tasks into one workflow status with one call, for example every finished task from In Review to Done. "
                             + "Suited to two or more tasks that get the same status; set_task_status moves one task and returns it. "
                             + "A status belongs to one project, so all the tasks must be in the project of the status. "
                             + "If one of the tasks is refused, no task changes. "
                             + "A person who follows more than one of the tasks gets one summary message.")
                .input(McpSchemaGenerator.forInput(McpBatchSetTaskStatusInput.class))
                .output(McpSchemaGenerator.forType(McpTaskBatchAcknowledgementView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpBatchSetTaskStatusInput input = args.bind(McpBatchSetTaskStatusInput.class);
        TaskBatchWorkflowStatusUpdateRequest request = new TaskBatchWorkflowStatusUpdateRequest();
        request.setWorkspaceId(input.getWorkspaceId());
        request.setTaskIds(input.getTaskIds());
        request.setWorkflowStatusId(input.getWorkflowStatusId());
        context.setWorkspaceId(input.getWorkspaceId());
        taskBatchUpdateManager.updateWorkflowStatusOfEachTask(request);
        return McpToolResult.of(McpTaskBatchAcknowledgementView.of(Set.copyOf(input.getTaskIds()).size()));
    }
}

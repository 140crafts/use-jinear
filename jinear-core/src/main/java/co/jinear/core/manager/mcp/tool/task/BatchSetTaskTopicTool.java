package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskBatchUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpBatchSetTaskTopicInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskBatchAcknowledgementView;
import co.jinear.core.model.request.task.TaskBatchTopicUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class BatchSetTaskTopicTool implements McpTool {

    private final TaskBatchUpdateManager taskBatchUpdateManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("batch_set_task_topic")
                .title("Set or remove the topic of many tasks")
                .description("Gives many tasks one topic with one call, or removes the topic from all of them. "
                             + "Suited to two or more tasks that get the same topic; update_task changes one task. "
                             + "A topic belongs to one project, so all the tasks must be in the project of the topic. "
                             + "If one of the tasks is refused, no task changes. "
                             + "A person who follows more than one of the tasks gets one summary message.")
                .input(McpSchemaGenerator.forInput(McpBatchSetTaskTopicInput.class))
                .output(McpSchemaGenerator.forType(McpTaskBatchAcknowledgementView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpBatchSetTaskTopicInput input = args.bind(McpBatchSetTaskTopicInput.class);
        TaskBatchTopicUpdateRequest request = new TaskBatchTopicUpdateRequest();
        request.setWorkspaceId(input.getWorkspaceId());
        request.setTaskIds(input.getTaskIds());
        request.setTopicId(StringUtils.trimToNull(input.getTopicId()));
        context.setWorkspaceId(input.getWorkspaceId());
        taskBatchUpdateManager.updateTopicOfEachTask(request);
        return McpToolResult.of(McpTaskBatchAcknowledgementView.of(Set.copyOf(input.getTaskIds()).size()));
    }
}

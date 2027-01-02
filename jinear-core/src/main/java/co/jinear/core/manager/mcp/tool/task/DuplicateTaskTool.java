package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskDuplicateManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpDuplicateTaskInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskDetailEnvelopeView;
import co.jinear.core.model.mcp.view.McpTaskDetailView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DuplicateTaskTool implements McpTool {

    private final TaskDuplicateManager taskDuplicateManager;
    private final McpViewConverter mcpViewConverter;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("duplicate_task")
                .title("Duplicate a task")
                .description("Makes a new task in the same project from an existing one. "
                             + "Copies the title, body, topic, dates, assignee, collaborators, custom field values, checklists and the parent of a subtask. "
                             + "The signed in account owns the copy, and the copy starts in the first BACKLOG status with every checklist item unchecked. "
                             + "Comments, attachments, reminders, boards and subtasks are not copied. "
                             + "Returns the new task in full, including its reference such as ENG-42.")
                .input(McpSchemaGenerator.forInput(McpDuplicateTaskInput.class))
                .output(McpSchemaGenerator.single("task", "The new task, with its details.", McpTaskDetailView.class))
                .write()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpDuplicateTaskInput input = args.bind(McpDuplicateTaskInput.class);
        TaskDto duplicatedTask = taskDuplicateManager.duplicateTask(input.getTaskId()).getTaskDto();
        context.setWorkspaceId(duplicatedTask.getWorkspaceId());
        McpTaskDetailView taskDetailView = mcpViewConverter.taskDetail(duplicatedTask);
        return McpToolResult.of(McpTaskDetailEnvelopeView.of(taskDetailView));
    }
}

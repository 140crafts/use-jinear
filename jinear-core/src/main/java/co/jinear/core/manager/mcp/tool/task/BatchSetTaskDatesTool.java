package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskBatchUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpBatchSetTaskDatesInput;
import co.jinear.core.model.mcp.input.McpTaskDatesInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskBatchAcknowledgementView;
import co.jinear.core.model.request.task.TaskBatchDatesUpdateRequest;
import co.jinear.core.model.request.task.TaskIdWithDatesUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class BatchSetTaskDatesTool implements McpTool {

    private final TaskBatchUpdateManager taskBatchUpdateManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("batch_set_task_dates")
                .title("Change the dates of many tasks")
                .description("Changes the start and due dates of many tasks with one call. Each task gets its own dates, for example when a plan moves by a week. "
                             + "Suited to two or more tasks; update_task changes one task. "
                             + "The new dates replace both dates of the task. The tasks can be in different projects of the workspace. "
                             + "If one of the tasks is refused, no task changes. "
                             + "A person who follows more than one of the tasks gets one summary message.")
                .input(McpSchemaGenerator.forInput(McpBatchSetTaskDatesInput.class))
                .output(McpSchemaGenerator.forType(McpTaskBatchAcknowledgementView.class))
                .write()
                .idempotent()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpBatchSetTaskDatesInput input = args.bind(McpBatchSetTaskDatesInput.class);
        if (!args.hasInEachItem("tasks", "startDate", "dueDate")) {
            return McpToolResult.error("mcp.error.task.batch-dates-pair");
        }
        TaskBatchDatesUpdateRequest request = new TaskBatchDatesUpdateRequest();
        request.setWorkspaceId(input.getWorkspaceId());
        request.setDatesOfTasks(input.getTasks().stream().map(this::datesOfTask).toList());
        context.setWorkspaceId(input.getWorkspaceId());
        taskBatchUpdateManager.updateDatesOfEachTask(request);
        return McpToolResult.of(McpTaskBatchAcknowledgementView.of(input.getTasks().size()));
    }

    private TaskIdWithDatesUpdateRequest datesOfTask(McpTaskDatesInput taskDatesInput) {
        TaskIdWithDatesUpdateRequest datesOfTask = new TaskIdWithDatesUpdateRequest();
        datesOfTask.setTaskId(taskDatesInput.getTaskId());
        datesOfTask.setAssignedDate(taskDatesInput.getStartDate());
        datesOfTask.setDueDate(taskDatesInput.getDueDate());
        datesOfTask.setHasPreciseAssignedDate(Objects.nonNull(taskDatesInput.getStartDate()));
        datesOfTask.setHasPreciseDueDate(Objects.nonNull(taskDatesInput.getDueDate()));
        return datesOfTask;
    }
}

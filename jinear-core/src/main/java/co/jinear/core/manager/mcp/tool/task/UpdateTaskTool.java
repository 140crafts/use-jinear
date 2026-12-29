package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.task.TaskCustomFieldValueManager;
import co.jinear.core.manager.task.TaskUpdateManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpCustomFieldValueInput;
import co.jinear.core.model.mcp.input.McpUpdateTaskInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpTaskAcknowledgementView;
import co.jinear.core.model.request.task.TaskAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskCollaboratorUpdateRequest;
import co.jinear.core.model.request.task.TaskDateUpdateRequest;
import co.jinear.core.model.request.task.TaskUpdateDescriptionRequest;
import co.jinear.core.model.request.task.TaskUpdateTitleRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UpdateTaskTool implements McpTool {

    private final TaskUpdateManager taskUpdateManager;
    private final TaskCustomFieldValueManager taskCustomFieldValueManager;

    @Override
    public McpToolDefinition definition() {
        return McpToolDefinitionBuilder
                .named("update_task")
                .title("Update a task")
                .description("Changes a task's title, body, dates, assignee, topic, collaborators or custom field values. "
                             + "Supply only the fields to change; anything omitted is left alone. "
                             + "Dates are the one exception: Jinear stores start and due as a pair, so supply "
                             + "both together. Use set_task_status to move a task between workflow statuses. "
                             + "To change the assignee, the topic or the dates of two or more tasks, batch_set_task_assignee, "
                             + "batch_set_task_topic and batch_set_task_dates need only one call each.")
                .input(McpSchemaGenerator.forInput(McpUpdateTaskInput.class))
                .output(McpSchemaGenerator.acknowledgement("taskId", "The task that was updated."))
                .write()
                .scopes(OauthScope.TASKS_WRITE)
                .build();
    }

    @Override
    public McpToolResult call(McpToolContext context, McpToolArguments args) {
        McpUpdateTaskInput input = args.bind(McpUpdateTaskInput.class);
        if (mentionsOneDateOnly(args)) {
            return McpToolResult.error("mcp.error.task.dates-pair");
        }

        boolean titleChanged = applyTitle(input);
        boolean descriptionChanged = applyDescription(input);
        boolean assigneeChanged = applyAssignee(input);
        boolean datesChanged = applyDates(input, args);
        boolean topicChanged = applyTopic(input);
        boolean collaboratorsChanged = applyCollaborators(input, args);
        boolean customFieldValuesChanged = applyCustomFieldValues(input);

        if (!(titleChanged || descriptionChanged || assigneeChanged || datesChanged || topicChanged || collaboratorsChanged || customFieldValuesChanged)) {
            return McpToolResult.error("mcp.error.task.nothing-to-update");
        }
        return McpToolResult.of(McpTaskAcknowledgementView.of(input.getTaskId()));
    }

    private boolean mentionsOneDateOnly(McpToolArguments args) {
        return args.has("startDate") != args.has("dueDate");
    }

    private boolean applyTitle(McpUpdateTaskInput input) {
        if (Objects.isNull(input.getTitle())) {
            return false;
        }
        TaskUpdateTitleRequest request = new TaskUpdateTitleRequest();
        request.setTitle(input.getTitle());
        taskUpdateManager.updateTaskTitle(input.getTaskId(), request);
        return true;
    }

    private boolean applyDescription(McpUpdateTaskInput input) {
        if (Objects.isNull(input.getDescription())) {
            return false;
        }
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription(input.getDescription());
        taskUpdateManager.updateTaskDescription(input.getTaskId(), request);
        return true;
    }

    private boolean applyAssignee(McpUpdateTaskInput input) {
        if (Objects.isNull(input.getAssignedTo())) {
            return false;
        }
        TaskAssigneeUpdateRequest request = new TaskAssigneeUpdateRequest();
        request.setAssigneeId(input.getAssignedTo().isBlank() ? null : input.getAssignedTo());
        taskUpdateManager.updateTaskAssignee(input.getTaskId(), request);
        return true;
    }

    private boolean applyDates(McpUpdateTaskInput input, McpToolArguments args) {
        if (!args.has("startDate") && !args.has("dueDate")) {
            return false;
        }
        TaskDateUpdateRequest request = new TaskDateUpdateRequest();
        request.setAssignedDate(input.getStartDate());
        request.setDueDate(input.getDueDate());
        request.setHasPreciseAssignedDate(Objects.nonNull(input.getStartDate()));
        request.setHasPreciseDueDate(Objects.nonNull(input.getDueDate()));
        taskUpdateManager.updateTaskDates(input.getTaskId(), request);
        return true;
    }

    private boolean applyTopic(McpUpdateTaskInput input) {
        if (Objects.isNull(input.getTopicId())) {
            return false;
        }
        if (input.getTopicId().isBlank()) {
            taskUpdateManager.removeTaskTopic(input.getTaskId());
            return true;
        }
        taskUpdateManager.updateTaskTopic(input.getTaskId(), input.getTopicId());
        return true;
    }

    private boolean applyCollaborators(McpUpdateTaskInput input, McpToolArguments args) {
        if (!args.has("collaboratorIds")) {
            return false;
        }
        TaskCollaboratorUpdateRequest request = new TaskCollaboratorUpdateRequest();
        request.setCollaboratorIds(input.getCollaboratorIds());
        taskUpdateManager.updateTaskCollaborators(input.getTaskId(), request);
        return true;
    }

    private boolean applyCustomFieldValues(McpUpdateTaskInput input) {
        List<McpCustomFieldValueInput> customFieldValueInputs = Optional.ofNullable(input.getCustomFieldValues()).orElseGet(List::of);
        customFieldValueInputs.forEach(customFieldValueInput -> applyCustomFieldValue(input.getTaskId(), customFieldValueInput));
        return !customFieldValueInputs.isEmpty();
    }

    private void applyCustomFieldValue(String taskId, McpCustomFieldValueInput customFieldValueInput) {
        if (hasNoValueWhichMeansClearTheField(customFieldValueInput)) {
            taskCustomFieldValueManager.clearFieldValuesOfTask(taskId, customFieldValueInput.getFieldId());
            return;
        }
        TaskCustomFieldValueRequest request = customFieldValueRequest(customFieldValueInput);
        taskCustomFieldValueManager.replaceFieldValuesOfTask(taskId, customFieldValueInput.getFieldId(), request);
    }

    private boolean hasNoValueWhichMeansClearTheField(McpCustomFieldValueInput customFieldValueInput) {
        return StringUtils.isBlank(customFieldValueInput.getText())
               && Objects.isNull(customFieldValueInput.getNumber())
               && Objects.isNull(customFieldValueInput.getDate())
               && Objects.isNull(customFieldValueInput.getChecked())
               && isEmpty(customFieldValueInput.getOptionIds())
               && isEmpty(customFieldValueInput.getAccountIds());
    }

    private boolean isEmpty(List<String> ids) {
        return Objects.isNull(ids) || ids.isEmpty();
    }

    private TaskCustomFieldValueRequest customFieldValueRequest(McpCustomFieldValueInput customFieldValueInput) {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue(customFieldValueInput.getText());
        request.setNumberValue(customFieldValueInput.getNumber());
        request.setDateValue(customFieldValueInput.getDate());
        request.setBooleanValue(customFieldValueInput.getChecked());
        request.setOptionIds(customFieldValueInput.getOptionIds());
        request.setAccountIds(customFieldValueInput.getAccountIds());
        return request;
    }
}

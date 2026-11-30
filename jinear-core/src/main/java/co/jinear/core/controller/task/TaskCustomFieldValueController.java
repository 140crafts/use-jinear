package co.jinear.core.controller.task;

import co.jinear.core.manager.task.TaskCustomFieldValueManager;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/task/update/{taskId}/custom-field")
public class TaskCustomFieldValueController {

    private final TaskCustomFieldValueManager taskCustomFieldValueManager;

    @PutMapping("/{taskCustomFieldId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse replaceFieldValuesOfTask(@PathVariable String taskId,
                                                 @PathVariable String taskCustomFieldId,
                                                 @Valid @RequestBody TaskCustomFieldValueRequest taskCustomFieldValueRequest) {
        return taskCustomFieldValueManager.replaceFieldValuesOfTask(taskId, taskCustomFieldId, taskCustomFieldValueRequest);
    }

    @DeleteMapping("/{taskCustomFieldId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse clearFieldValuesOfTask(@PathVariable String taskId,
                                               @PathVariable String taskCustomFieldId) {
        return taskCustomFieldValueManager.clearFieldValuesOfTask(taskId, taskCustomFieldId);
    }
}

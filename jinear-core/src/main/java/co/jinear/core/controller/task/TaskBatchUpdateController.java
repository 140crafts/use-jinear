package co.jinear.core.controller.task;

import co.jinear.core.manager.task.TaskBatchUpdateManager;
import co.jinear.core.model.request.task.TaskBatchAssigneeUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchDatesUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchTopicUpdateRequest;
import co.jinear.core.model.request.task.TaskBatchWorkflowStatusUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/task/batch-update")
public class TaskBatchUpdateController {

    private final TaskBatchUpdateManager taskBatchUpdateManager;

    @PutMapping("/workflow-status")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateWorkflowStatusOfEachTask(@Valid @RequestBody TaskBatchWorkflowStatusUpdateRequest request) {
        return taskBatchUpdateManager.updateWorkflowStatusOfEachTask(request);
    }

    @PutMapping("/topic")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateTopicOfEachTask(@Valid @RequestBody TaskBatchTopicUpdateRequest request) {
        return taskBatchUpdateManager.updateTopicOfEachTask(request);
    }

    @PutMapping("/assignee")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateAssigneeOfEachTask(@Valid @RequestBody TaskBatchAssigneeUpdateRequest request) {
        return taskBatchUpdateManager.updateAssigneeOfEachTask(request);
    }

    @PutMapping("/dates")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateDatesOfEachTask(@Valid @RequestBody TaskBatchDatesUpdateRequest request) {
        return taskBatchUpdateManager.updateDatesOfEachTask(request);
    }
}

package co.jinear.core.controller.task;

import co.jinear.core.manager.task.TaskDuplicateManager;
import co.jinear.core.manager.task.TaskInitializeManager;
import co.jinear.core.manager.task.TaskRetrieveManager;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.response.task.TaskResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/task")
public class TaskController {

    private final TaskInitializeManager taskInitializeManager;
    private final TaskRetrieveManager taskRetrieveManager;
    private final TaskDuplicateManager taskDuplicateManager;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse initializeTask(@Valid @RequestBody TaskInitializeRequest taskInitializeRequest) {
        return taskInitializeManager.initializeTask(taskInitializeRequest);
    }

    @PostMapping("/{taskId}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse duplicateTask(@PathVariable String taskId) {
        return taskDuplicateManager.duplicateTask(taskId);
    }

    @GetMapping("/from-workspace/{workspaceName}/{projectTag}-{tagNo}")
    @ResponseStatus(HttpStatus.OK)
    public TaskResponse retrieveWithWorkspaceNameAndProjectTagNo(@PathVariable String workspaceName,
                                                                 @PathVariable String projectTag,
                                                                 @PathVariable Integer tagNo) {
        return taskRetrieveManager.retrieveWithWorkspaceNameAndProjectTagNo(workspaceName, projectTag, tagNo);
    }
}

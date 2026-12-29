package co.jinear.core.controller.task;

import co.jinear.core.manager.task.TaskQuickFilterManager;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterCriteriaRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterInitializeRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.quickfilter.TaskQuickFilterListingResponse;
import co.jinear.core.model.response.task.quickfilter.TaskQuickFilterResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/task/quick-filter")
public class TaskQuickFilterController {

    private final TaskQuickFilterManager taskQuickFilterManager;

    @GetMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskQuickFilterListingResponse retrieveQuickFiltersOfProjectInOrder(@PathVariable String projectId) {
        return taskQuickFilterManager.retrieveQuickFiltersOfProjectInOrder(projectId);
    }

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskQuickFilterResponse initializeQuickFilter(@PathVariable String projectId,
                                                         @Valid @RequestBody TaskQuickFilterInitializeRequest taskQuickFilterInitializeRequest) {
        return taskQuickFilterManager.initializeQuickFilter(projectId, taskQuickFilterInitializeRequest);
    }

    @PutMapping("/{taskQuickFilterId}/name")
    @ResponseStatus(HttpStatus.OK)
    public TaskQuickFilterResponse updateName(@PathVariable String taskQuickFilterId,
                                              @Valid @RequestBody TaskQuickFilterNameUpdateRequest taskQuickFilterNameUpdateRequest) {
        return taskQuickFilterManager.updateName(taskQuickFilterId, taskQuickFilterNameUpdateRequest);
    }

    @PutMapping("/{taskQuickFilterId}/criteria")
    @ResponseStatus(HttpStatus.OK)
    public TaskQuickFilterResponse replaceCriteria(@PathVariable String taskQuickFilterId,
                                                   @Valid @RequestBody TaskQuickFilterCriteriaRequest taskQuickFilterCriteriaRequest) {
        return taskQuickFilterManager.replaceCriteria(taskQuickFilterId, taskQuickFilterCriteriaRequest);
    }

    @PutMapping("/{taskQuickFilterId}/hidden")
    @ResponseStatus(HttpStatus.OK)
    public TaskQuickFilterResponse updateIsHidden(@PathVariable String taskQuickFilterId,
                                                  @RequestParam Boolean isHidden) {
        return taskQuickFilterManager.updateIsHidden(taskQuickFilterId, isHidden);
    }

    @PutMapping("/{taskQuickFilterId}/change-order")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse changeOrder(@PathVariable String taskQuickFilterId,
                                    @RequestParam Integer newOrder) {
        return taskQuickFilterManager.changeOrder(taskQuickFilterId, newOrder);
    }

    @DeleteMapping("/{taskQuickFilterId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeQuickFilter(@PathVariable String taskQuickFilterId) {
        return taskQuickFilterManager.removeQuickFilter(taskQuickFilterId);
    }
}

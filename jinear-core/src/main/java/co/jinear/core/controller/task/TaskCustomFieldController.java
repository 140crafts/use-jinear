package co.jinear.core.controller.task;

import co.jinear.core.manager.task.TaskCustomFieldManager;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldOptionResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/task/custom-field")
public class TaskCustomFieldController {

    private final TaskCustomFieldManager taskCustomFieldManager;

    @GetMapping("/project/{projectId}/workspace-and-project-fields")
    @ResponseStatus(HttpStatus.OK)
    public TaskCustomFieldListingResponse retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(@PathVariable String projectId) {
        return taskCustomFieldManager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(projectId);
    }

    @GetMapping("/workspace/{workspaceId}/workspace-fields-only")
    @ResponseStatus(HttpStatus.OK)
    public TaskCustomFieldListingResponse retrieveCustomFieldsWorkspaceFieldsOnly(@PathVariable String workspaceId) {
        return taskCustomFieldManager.retrieveCustomFieldsWorkspaceFieldsOnly(workspaceId);
    }

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskCustomFieldResponse initializeProjectOwnField(@PathVariable String projectId,
                                                             @Valid @RequestBody TaskCustomFieldInitializeRequest taskCustomFieldInitializeRequest) {
        return taskCustomFieldManager.initializeProjectOwnField(projectId, taskCustomFieldInitializeRequest);
    }

    @PostMapping("/workspace/{workspaceId}")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskCustomFieldResponse initializeWorkspaceField(@PathVariable String workspaceId,
                                                            @Valid @RequestBody TaskCustomFieldInitializeRequest taskCustomFieldInitializeRequest) {
        return taskCustomFieldManager.initializeWorkspaceField(workspaceId, taskCustomFieldInitializeRequest);
    }

    @PutMapping("/project/{projectId}/reorder-project-own-fields")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse reorderProjectOwnFields(@PathVariable String projectId,
                                                @Valid @RequestBody TaskCustomFieldReorderRequest taskCustomFieldReorderRequest) {
        return taskCustomFieldManager.reorderProjectOwnFields(projectId, taskCustomFieldReorderRequest);
    }

    @PutMapping("/workspace/{workspaceId}/reorder-workspace-fields")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse reorderWorkspaceFields(@PathVariable String workspaceId,
                                               @Valid @RequestBody TaskCustomFieldReorderRequest taskCustomFieldReorderRequest) {
        return taskCustomFieldManager.reorderWorkspaceFields(workspaceId, taskCustomFieldReorderRequest);
    }

    @PutMapping("/{taskCustomFieldId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskCustomFieldResponse updateFieldNameAndSettings(@PathVariable String taskCustomFieldId,
                                                              @Valid @RequestBody TaskCustomFieldUpdateRequest taskCustomFieldUpdateRequest) {
        return taskCustomFieldManager.updateFieldNameAndSettings(taskCustomFieldId, taskCustomFieldUpdateRequest);
    }

    @DeleteMapping("/{taskCustomFieldId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeFieldAndItsValues(@PathVariable String taskCustomFieldId) {
        return taskCustomFieldManager.removeFieldAndItsValues(taskCustomFieldId);
    }

    @PostMapping("/{taskCustomFieldId}/option")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskCustomFieldOptionResponse initializeOption(@PathVariable String taskCustomFieldId,
                                                          @Valid @RequestBody TaskCustomFieldOptionRequest taskCustomFieldOptionRequest) {
        return taskCustomFieldManager.initializeOption(taskCustomFieldId, taskCustomFieldOptionRequest);
    }

    @PutMapping("/{taskCustomFieldId}/option/{taskCustomFieldOptionId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskCustomFieldOptionResponse updateOptionLabelAndColor(@PathVariable String taskCustomFieldId,
                                                                   @PathVariable String taskCustomFieldOptionId,
                                                                   @Valid @RequestBody TaskCustomFieldOptionRequest taskCustomFieldOptionRequest) {
        return taskCustomFieldManager.updateOptionLabelAndColor(taskCustomFieldId, taskCustomFieldOptionId, taskCustomFieldOptionRequest);
    }

    @DeleteMapping("/{taskCustomFieldId}/option/{taskCustomFieldOptionId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse removeOptionKeepingTaskValues(@PathVariable String taskCustomFieldId,
                                                      @PathVariable String taskCustomFieldOptionId) {
        return taskCustomFieldManager.removeOptionKeepingTaskValues(taskCustomFieldId, taskCustomFieldOptionId);
    }

    @PutMapping("/{taskCustomFieldId}/reorder-options")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse reorderOptionsOfField(@PathVariable String taskCustomFieldId,
                                       @Valid @RequestBody TaskCustomFieldOptionReorderRequest taskCustomFieldOptionReorderRequest) {
        return taskCustomFieldManager.reorderOptionsOfField(taskCustomFieldId, taskCustomFieldOptionReorderRequest);
    }
}

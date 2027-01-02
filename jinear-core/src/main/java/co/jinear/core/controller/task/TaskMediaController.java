package co.jinear.core.controller.task;

import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.request.media.MediaUploadUrlRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.media.MediaUploadUrlResponse;
import co.jinear.core.model.response.task.TaskMediaResponse;
import co.jinear.core.model.response.task.TaskMediaUploadResponse;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/task/media")
public class TaskMediaController {

    private final TaskMediaManager taskMediaManager;

    @GetMapping(value = "/{taskId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskMediaResponse retrieveTaskMediaList(@PathVariable String taskId) {
        return taskMediaManager.retrieveTaskMediaList(taskId);
    }

    @GetMapping(value = "/from-project/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    public TaskPaginatedMediaResponse retrieveTaskMediaListFromProject(@PathVariable String projectId,
                                                                       @RequestParam(required = false, defaultValue = "0") Integer page) {
        return taskMediaManager.retrieveTaskMediaListFromProject(projectId, page);
    }

    @PostMapping(value = "/{taskId}/upload", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.OK)
    public TaskMediaUploadResponse uploadTaskMedia(@PathVariable String taskId,
                                                   @RequestParam("file") MultipartFile file) {
        return taskMediaManager.uploadTaskMedia(taskId, file);
    }

    @DeleteMapping(value = "/{taskId}/delete/{mediaId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse deleteTaskMedia(@PathVariable String taskId,
                                        @PathVariable String mediaId) {
        return taskMediaManager.deleteTaskMedia(taskId, mediaId);
    }

    @GetMapping(value = "/{taskId}/download/{mediaId}")
    @ResponseStatus(HttpStatus.OK)
    public void downloadTaskMedia(@PathVariable String taskId,
                                  @PathVariable String mediaId,
                                  @RequestParam(required = false, defaultValue = "false") boolean download,
                                  HttpServletResponse response) throws IOException {
        taskMediaManager.downloadTaskMedia(response, taskId, mediaId, download);
    }

    @PostMapping(value = "/{taskId}/update-visibility/{mediaId}/{mediaVisibilityType}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateTaskMediaVisibility(@PathVariable String taskId,
                                                  @PathVariable String mediaId,
                                                  @PathVariable MediaVisibilityType mediaVisibilityType) {
        return taskMediaManager.updateTaskMediaVisibility(taskId, mediaId, mediaVisibilityType);
    }

    @PostMapping(value = "/{taskId}/upload-url")
    @ResponseStatus(HttpStatus.OK)
    public MediaUploadUrlResponse retrieveTaskMediaUploadUrl(@PathVariable String taskId,
                                                             @Valid @RequestBody MediaUploadUrlRequest mediaUploadUrlRequest) {
        return taskMediaManager.retrieveTaskMediaUploadUrl(taskId, mediaUploadUrlRequest);
    }

    @PostMapping(value = "/{taskId}/upload-url/notify/{mediaId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse notifyUploadCompleted(@PathVariable String taskId,
                                              @PathVariable String mediaId) {
        return taskMediaManager.notifyUploadCompleted(taskId, mediaId);
    }
}

package co.jinear.core.manager.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.request.media.MediaUploadUrlRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.media.MediaUploadUrlResponse;
import co.jinear.core.model.response.task.TaskMediaResponse;
import co.jinear.core.model.response.task.TaskMediaUploadResponse;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.media.TaskMediaOperationService;
import co.jinear.core.service.task.media.TaskMediaRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceMediaLimitQueryService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskMediaManager {

    private final TaskMediaOperationService taskMediaOperationService;
    private final TaskMediaRetrieveService taskMediaRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskAccessValidator taskAccessValidator;
    private final WorkspaceTierValidator workspaceTierValidator;
    private final WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;
    private final TaskActivityService taskActivityService;
    private final ProjectAccessValidator projectAccessValidator;
    private final ProjectRetrieveService projectRetrieveService;
    private final TaskFtsRefreshService taskFtsRefreshService;
    private final MediaRetrieveService mediaRetrieveService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    public TaskMediaResponse retrieveTaskMediaList(String taskId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        log.info("Retrieve task media list has started. currentAccountId: {}", currentAccountId);
        List<MediaDto> taskRelatedMedia = taskMediaRetrieveService.retrieveTaskRelatedMedia(taskId);
        return mapResponse(taskRelatedMedia);
    }

    public TaskPaginatedMediaResponse retrieveTaskMediaListFromProject(String projectId, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        projectAccessValidator.validateProjectAccess(currentAccountId, projectDto);
        log.info("Retrieve task media list from project has started. accountId: {}, page: {}", currentAccountId, page);
        ProjectTaskVisibilityType taskVisibility = projectDto.getTaskVisibility();
        PageDto<TaskMediaDto> data = ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS.equals(taskVisibility) ?
                taskMediaRetrieveService.retrieveAllFromWorkspaceAndProject(projectDto.getWorkspaceId(), projectDto.getProjectId(), MediaFileUploadStatusType.COMPLETED, page) :
                taskMediaRetrieveService.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(projectDto.getWorkspaceId(), projectDto.getProjectId(), currentAccountId, MediaFileUploadStatusType.COMPLETED, page);
        PageDto<TaskMediaDto> dataWithHiddenRelationsMasked = maskRelationsHiddenFromAccountInTasksOfMedia(currentAccountId, data);
        return mapResponse(dataWithHiddenRelationsMasked);
    }

    private PageDto<TaskMediaDto> maskRelationsHiddenFromAccountInTasksOfMedia(String accountId, PageDto<TaskMediaDto> taskMediaDtoPage) {
        List<TaskDto> tasksOfMedia = taskMediaDtoPage.getContent()
                .stream()
                .map(TaskMediaDto::getTask)
                .filter(Objects::nonNull)
                .toList();
        taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(accountId, tasksOfMedia);
        return taskMediaDtoPage;
    }

    public TaskMediaUploadResponse uploadTaskMedia(String taskId, MultipartFile file) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        workspaceTierValidator.validateWorkspaceTier(taskDto.getWorkspaceId(), WorkspaceTier.PRO);
        workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(taskDto.getWorkspaceId(), file.getSize(), WorkspaceTier.PRO);
        log.info("Upload task media has started. currentAccountId: {}", currentAccountId);
        AccessibleMediaDto accessibleMediaDto = taskMediaOperationService.upload(currentAccountId, taskDto, file);
        taskActivityService.initializeTaskAttachmentAddedActivity(currentAccountId, currentAccountSessionId, taskDto, accessibleMediaDto.getMediaId());
        taskFtsRefreshService.markDirty();
        return new TaskMediaUploadResponse(accessibleMediaDto.getMediaId());
    }

    public BaseResponse deleteTaskMedia(String taskId, String mediaId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        log.info("Delete task media has started. currentAccountId: {}", currentAccountId);
        AccessibleMediaDto accessibleMediaDto = taskMediaOperationService.delete(currentAccountId, mediaId, taskId);
        taskActivityService.initializeTaskAttachmentDeletedActivity(currentAccountId, currentAccountSessionId, taskDto, accessibleMediaDto);
        taskFtsRefreshService.markDirty();
        return new BaseResponse();
    }

    public void downloadTaskMedia(HttpServletResponse response, String taskId, String mediaId, boolean savesFile) throws IOException {
        String currentAccountId = sessionInfoService.currentAccountId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        AccessibleMediaDto accessibleMediaDto = taskMediaRetrieveService.retrieveAccessible(taskId, mediaId, MediaFileUploadStatusType.COMPLETED);
        String redirectUrl = savesFile ? taskMediaRetrieveService.retrieveDownloadLinkThatSavesFile(accessibleMediaDto) : retrieveLinkThatOpensFile(accessibleMediaDto);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"%s\"".formatted(accessibleMediaDto.getOriginalName()));
        response.sendRedirect(redirectUrl);
    }

    public BaseResponse updateTaskMediaVisibility(String taskId, String mediaId, MediaVisibilityType mediaVisibilityType) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        validateMediaRelatedWithTask(taskId, mediaId);
        log.info("Update task media visibility has started. currentAccountId: {}", currentAccountId);
        MediaDto mediaDtoBeforeChange = mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(mediaId, taskId);
        taskMediaOperationService.updateMediaVisibility(mediaId, mediaVisibilityType);
        taskActivityService.initializeTaskAttachmentVisibilityChangedActivity(currentAccountId, currentAccountSessionId, taskDto, mediaDtoBeforeChange, mediaVisibilityType);
        return new BaseResponse();
    }

    public MediaUploadUrlResponse retrieveTaskMediaUploadUrl(String taskId, MediaUploadUrlRequest mediaUploadUrlRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        workspaceTierValidator.validateWorkspaceTier(taskDto.getWorkspaceId(), WorkspaceTier.PRO);
        workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(taskDto.getWorkspaceId(), mediaUploadUrlRequest.getFileSize(), WorkspaceTier.PRO);
        log.info("Retrieve task media upload url has started. currentAccountId: {}", currentAccountId);
        WaitingMediaResultDto waitingMediaResultDto = taskMediaOperationService.retrieveUploadUrl(currentAccountId, taskDto, mediaUploadUrlRequest.getOriginalName(), mediaUploadUrlRequest.getContentType(), mediaUploadUrlRequest.getFileSize());
        return mapResponse(waitingMediaResultDto);
    }

    public BaseResponse notifyUploadCompleted(String taskId, String mediaId) {
        completeTaskMediaUpload(taskId, mediaId);
        return new BaseResponse();
    }

    public MediaDto completeTaskMediaUpload(String taskId, String mediaId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        validateMediaRelatedWithTask(taskId, mediaId);
        validateMediaFileExistsInStorage(mediaId);
        log.info("Complete task media upload has started. currentAccountId: {}, mediaId: {}", currentAccountId, mediaId);
        boolean completedNow = taskMediaOperationService.updateTaskMediaAsCompleted(mediaId);
        if (completedNow) {
            taskActivityService.initializeTaskAttachmentAddedActivity(currentAccountId, currentAccountSessionId, taskDto, mediaId);
        }
        taskFtsRefreshService.markDirty();
        return taskMediaRetrieveService.retrieve(taskId, mediaId);
    }

    private String retrieveLinkThatOpensFile(AccessibleMediaDto accessibleMediaDto) {
        return MediaVisibilityType.PRIVATE.equals(accessibleMediaDto.getVisibility()) ? taskMediaRetrieveService.retrievePublicDownloadLink(accessibleMediaDto) : accessibleMediaDto.getUrl();
    }

    private void validateMediaRelatedWithTask(String taskId, String mediaId) {
        boolean isRelated = mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(mediaId, taskId);
        if (!isRelated) {
            throw new NoAccessException();
        }
    }

    private void validateMediaFileExistsInStorage(String mediaId) {
        boolean isInStorage = mediaRetrieveService.checkMediaFileExistsInStorage(mediaId);
        if (!isInStorage) {
            throw new BusinessException("media.upload.file-not-in-storage");
        }
    }

    private TaskMediaResponse mapResponse(List<MediaDto> taskRelatedMedia) {
        TaskMediaResponse taskMediaResponse = new TaskMediaResponse();
        taskMediaResponse.setData(taskRelatedMedia);
        return taskMediaResponse;
    }

    private TaskPaginatedMediaResponse mapResponse(PageDto<TaskMediaDto> data) {
        TaskPaginatedMediaResponse taskPaginatedMediaResponse = new TaskPaginatedMediaResponse();
        taskPaginatedMediaResponse.setData(data);
        return taskPaginatedMediaResponse;
    }

    private MediaUploadUrlResponse mapResponse(WaitingMediaResultDto waitingMediaResultDto) {
        MediaUploadUrlResponse mediaUploadUrlResponse = new MediaUploadUrlResponse();
        mediaUploadUrlResponse.setWaitingMediaResultDto(waitingMediaResultDto);
        return mediaUploadUrlResponse;
    }
}

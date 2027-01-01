package co.jinear.core.service.task.media;

import co.jinear.core.converter.task.TaskMediaDtoConverter;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.task.TaskMediaDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.repository.TaskMediaRepository;
import co.jinear.core.service.media.MediaRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskMediaRetrieveService {

    private static final int PAGE_SIZE = 250;

    private final MediaRetrieveService mediaRetrieveService;
    private final TaskMediaRepository taskMediaRepository;
    private final TaskMediaDtoConverter taskMediaDtoConverter;

    public MediaDto retrieve(String taskId, String mediaId) {
        log.info("Retrieve task media has started. taskId: {}, mediaId: {}", taskId, mediaId);
        return mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(mediaId, taskId);
    }

    public MediaDto retrieveInclDeleted(String taskId, String mediaId) {
        log.info("Retrieve task media including deleted has started. taskId: {}, mediaId: {}", taskId, mediaId);
        return mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectIdIncludingPassive(mediaId, taskId);
    }

    public PageDto<TaskMediaDto> retrieveAllFromWorkspaceAndProject(String workspaceId, String projectId, MediaFileUploadStatusType mediaFileUploadStatusType, int page) {
        log.info("Retrieve all media from workspace and project has started. workspaceId: {}, projectId: {}, page: {}", workspaceId, projectId, page);
        Page<TaskMediaDto> result = taskMediaRepository.retrieveAllFromWorkspaceAndProject(workspaceId, projectId, mediaFileUploadStatusType, PageRequest.of(page, PAGE_SIZE))
                .map(taskMediaDtoConverter::convert);
        return new PageDto<>(result);
    }

    public PageDto<TaskMediaDto> retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(String workspaceId, String projectId, String ownerOrAssigneeId, MediaFileUploadStatusType mediaFileUploadStatusType, int page) {
        log.info("Retrieve all media from workspace and project has started. workspaceId: {}, projectId: {}, ownerOrAssigneeId: {}, page: {}", workspaceId, projectId, ownerOrAssigneeId, page);
        Page<TaskMediaDto> result = taskMediaRepository.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(workspaceId, projectId, ownerOrAssigneeId, mediaFileUploadStatusType, PageRequest.of(page, PAGE_SIZE))
                .map(taskMediaDtoConverter::convert);
        return new PageDto<>(result);
    }

    public AccessibleMediaDto retrieveAccessible(String taskId, String mediaId, MediaFileUploadStatusType uploadStatus) {
        log.info("Retrieve task media has started. taskId: {}, mediaId: {}, uploadStatus: {}", taskId, mediaId, uploadStatus);
        return mediaRetrieveService.retrieveAccessibleMediaWithMediaIdAndRelatedObjectId(mediaId, taskId, uploadStatus);
    }

    public List<MediaDto> retrieveTaskRelatedMedia(String taskId) {
        log.info("Retrieve task related media has started. taskId: {}", taskId);
        return mediaRetrieveService.retrieveAllByRelatedObject(taskId, FileType.TASK_FILE);
    }

    public String retrievePublicDownloadLink(AccessibleMediaDto accessibleMediaDto) {
        log.info("Retrieve public link for task media has started.");
        return mediaRetrieveService.retrievePresignedPublicDownloadLink(accessibleMediaDto).toString();
    }

    public String retrieveDownloadLinkThatSavesFile(AccessibleMediaDto accessibleMediaDto) {
        log.info("Retrieve download link that saves file for task media has started.");
        return mediaRetrieveService.retrievePresignedDownloadLinkThatSavesFile(accessibleMediaDto).toString();
    }
}

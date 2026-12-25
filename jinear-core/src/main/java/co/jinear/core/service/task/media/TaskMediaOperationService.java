package co.jinear.core.service.task.media;

import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.model.vo.media.InitializeWaitingMediaVo;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskMediaOperationService {

    private final MediaOperationService mediaOperationService;
    private final MediaRetrieveService mediaRetrieveService;

    public AccessibleMediaDto upload(String ownerId, TaskDto taskDto, MultipartFile file) {
        log.info("Upload task file has started. ownerId: {}, taskId: {}, originalName: {}, size: {}", ownerId, taskDto.getTaskId(), file.getOriginalFilename(), file.getSize());
        InitializeMediaVo initializeMediaVo = mapInitializeMediaVo(ownerId, taskDto.getTaskId(), file);
        return mediaOperationService.initializeMedia(initializeMediaVo);
    }

    public AccessibleMediaDto delete(String responsibleAccountId, String mediaId, String taskId) {
        log.info("Delete task media has started. responsibleAccountId: {}, mediaId: {}, taskId: {}", responsibleAccountId, mediaId, taskId);
        MediaDto mediaDto = retrieveMedia(mediaId, taskId);
        return delete(responsibleAccountId, mediaDto);
    }

    public WaitingMediaResultDto retrieveUploadUrl(String ownerId, TaskDto taskDto, String originalName, String contentType, long fileSize) {
        log.info("Retrieve upload url has started. ownerId: {}, taskId: {}, originalName: {}", ownerId, taskDto.getTaskId(), originalName);
        InitializeWaitingMediaVo initializeWaitingMediaVo = mapInitializeWaitingMediaVo(ownerId, taskDto.getTaskId(), originalName, contentType, fileSize);
        return mediaOperationService.initializeWaitingMediaAndGetPresignedUploadUrl(initializeWaitingMediaVo);
    }

    public boolean updateTaskMediaAsCompleted(String mediaId) {
        log.info("Update task media as completed has started. mediaId: {}", mediaId);
        return mediaOperationService.updateAsUploadCompleted(mediaId);
    }

    private AccessibleMediaDto delete(String responsibleAccountId, MediaDto mediaDto) {
        RemoveMediaVo removeMediaVo = new RemoveMediaVo();
        removeMediaVo.setMediaId(mediaDto.getMediaId());
        removeMediaVo.setResponsibleAccountId(responsibleAccountId);
        return mediaOperationService.deleteMedia(removeMediaVo);
    }

    private MediaDto retrieveMedia(String mediaId, String taskId) {
        log.info("Retrieve media with taskId and media id has started. mediaId: {}, taskId: {}", mediaId, taskId);
        return mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(mediaId, taskId);
    }

    private InitializeMediaVo mapInitializeMediaVo(String ownerId, String taskId, MultipartFile file) {
        InitializeMediaVo initializeMediaVo = new InitializeMediaVo();
        initializeMediaVo.setOwnerId(ownerId);
        initializeMediaVo.setRelatedObjectId(taskId);
        initializeMediaVo.setFile(file);
        initializeMediaVo.setFileType(FileType.TASK_FILE);
        initializeMediaVo.setMediaOwnerType(MediaOwnerType.TASK);
        initializeMediaVo.setVisibility(MediaVisibilityType.PRIVATE);
        return initializeMediaVo;
    }

    private InitializeWaitingMediaVo mapInitializeWaitingMediaVo(String ownerId, String taskId, String originalName, String contentType, long fileSize) {
        InitializeWaitingMediaVo initializeWaitingMediaVo = new InitializeWaitingMediaVo();
        initializeWaitingMediaVo.setOwnerId(ownerId);
        initializeWaitingMediaVo.setRelatedObjectId(taskId);
        initializeWaitingMediaVo.setFileType(FileType.TASK_FILE);
        initializeWaitingMediaVo.setMediaOwnerType(MediaOwnerType.TASK);
        initializeWaitingMediaVo.setVisibility(MediaVisibilityType.PRIVATE);
        initializeWaitingMediaVo.setOriginalName(originalName);
        initializeWaitingMediaVo.setContentType(contentType);
        initializeWaitingMediaVo.setFileSize(fileSize);
        return initializeWaitingMediaVo;
    }

    public void updateMediaAsTemporaryPublic(String mediaId) {
        log.info("Update media as public has started.");
        mediaOperationService.updateMediaAsTemporaryPublic(mediaId);
    }

    public void updateMediaVisibility(String mediaId, MediaVisibilityType mediaVisibilityType) {
        log.info("Update media visibility has started.");
        mediaOperationService.updateMediaVisibility(mediaId, mediaVisibilityType);
    }

    public void updateMediaAsPrivate(String mediaId) {
        log.info("Update media as private has started.");
        mediaOperationService.updateMediaAsPrivate(mediaId);
    }
}

package co.jinear.core.service.media;

import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.service.material.MaterialActivityService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.TaskRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaUploadActivityService {

    private static final String NO_SESSION = null;

    private final TaskRetrieveService taskRetrieveService;
    private final TaskActivityService taskActivityService;
    private final TaskFtsRefreshService taskFtsRefreshService;
    private final MaterialRetrieveService materialRetrieveService;
    private final MaterialActivityService materialActivityService;

    public void initializeUploadCompletedActivityOfOwner(MediaDto mediaDto) {
        log.info("Initialize upload completed activity of owner has started. mediaId: {}, mediaOwnerType: {}", mediaDto.getMediaId(), mediaDto.getMediaOwnerType());
        if (Objects.isNull(mediaDto.getOwnerId())) {
            log.info("Media has no owner. Skipping activity. mediaId: {}", mediaDto.getMediaId());
            return;
        }
        if (MediaOwnerType.TASK.equals(mediaDto.getMediaOwnerType())) {
            initializeTaskAttachmentAddedActivity(mediaDto);
        } else if (MediaOwnerType.MATERIAL.equals(mediaDto.getMediaOwnerType())) {
            initializeMaterialFileUploadCompletedActivity(mediaDto);
        }
    }

    private void initializeTaskAttachmentAddedActivity(MediaDto mediaDto) {
        TaskDto taskDto = taskRetrieveService.retrievePlain(mediaDto.getRelatedObjectId());
        taskActivityService.initializeTaskAttachmentAddedActivity(mediaDto.getOwnerId(), NO_SESSION, taskDto, mediaDto.getMediaId());
        taskFtsRefreshService.markDirty();
    }

    private void initializeMaterialFileUploadCompletedActivity(MediaDto mediaDto) {
        MaterialDto materialDto = materialRetrieveService.retrieve(mediaDto.getRelatedObjectId());
        materialActivityService.initializeMaterialFileUploadCompletedActivity(mediaDto.getOwnerId(), NO_SESSION, materialDto);
    }
}

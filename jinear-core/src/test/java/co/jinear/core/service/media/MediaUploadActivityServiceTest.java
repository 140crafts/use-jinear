package co.jinear.core.service.media;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.service.material.MaterialActivityService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.TaskRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MediaUploadActivityServiceTest extends BaseTest {

    private static final String MEDIA_ID = "media-1";
    private static final String OWNER_ID = "owner-1";
    private static final String RELATED_OBJECT_ID = "related-1";

    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private MaterialActivityService materialActivityService;

    private MediaUploadActivityService mediaUploadActivityService;

    @BeforeEach
    void setUp() {
        mediaUploadActivityService = new MediaUploadActivityService(
                taskRetrieveService,
                taskActivityService,
                taskFtsRefreshService,
                materialRetrieveService,
                materialActivityService
        );
    }

    @Test
    void should_initialize_attachment_added_activity_of_the_owner_for_media_of_a_task() {
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrievePlain(RELATED_OBJECT_ID)).thenReturn(taskDto);

        mediaUploadActivityService.initializeUploadCompletedActivityOfOwner(buildMediaDto(MediaOwnerType.TASK, OWNER_ID));

        verify(taskActivityService).initializeTaskAttachmentAddedActivity(OWNER_ID, null, taskDto, MEDIA_ID);
        verify(taskFtsRefreshService).markDirty();
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_initialize_file_upload_completed_activity_of_the_owner_for_media_of_a_material() {
        MaterialDto materialDto = new MaterialDto();
        when(materialRetrieveService.retrieve(RELATED_OBJECT_ID)).thenReturn(materialDto);

        mediaUploadActivityService.initializeUploadCompletedActivityOfOwner(buildMediaDto(MediaOwnerType.MATERIAL, OWNER_ID));

        verify(materialActivityService).initializeMaterialFileUploadCompletedActivity(OWNER_ID, null, materialDto);
        verifyNoInteractions(taskActivityService);
    }

    @Test
    void should_not_initialize_activity_when_media_has_no_owner() {
        mediaUploadActivityService.initializeUploadCompletedActivityOfOwner(buildMediaDto(MediaOwnerType.TASK, null));

        verifyNoInteractions(taskActivityService, materialActivityService);
    }

    @Test
    void should_not_initialize_activity_for_media_of_other_objects() {
        mediaUploadActivityService.initializeUploadCompletedActivityOfOwner(buildMediaDto(MediaOwnerType.RICH_TEXT, OWNER_ID));

        verifyNoInteractions(taskActivityService, materialActivityService);
    }

    private MediaDto buildMediaDto(MediaOwnerType mediaOwnerType, String ownerId) {
        MediaDto mediaDto = new MediaDto();
        mediaDto.setMediaId(MEDIA_ID);
        mediaDto.setOwnerId(ownerId);
        mediaDto.setRelatedObjectId(RELATED_OBJECT_ID);
        mediaDto.setMediaOwnerType(mediaOwnerType);
        return mediaDto;
    }
}

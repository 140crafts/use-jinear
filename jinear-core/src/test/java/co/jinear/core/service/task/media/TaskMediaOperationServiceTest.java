package co.jinear.core.service.task.media;

import co.jinear.core.configuration.BaseTest;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskMediaOperationServiceTest extends BaseTest {

    private static final String OWNER_ID = "owner-1";
    private static final String TASK_ID = "task-1";
    private static final String MEDIA_ID = "media-1";

    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;

    private TaskMediaOperationService taskMediaOperationService;

    @BeforeEach
    void setUp() {
        taskMediaOperationService = new TaskMediaOperationService(mediaOperationService, mediaRetrieveService);
    }

    @Test
    void should_initialize_private_task_file_media_when_uploading() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        MockMultipartFile file = new MockMultipartFile("file", "spec.pdf", "application/pdf", new byte[]{1});
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaOperationService.initializeMedia(Mockito.any(InitializeMediaVo.class))).thenReturn(accessibleMediaDto);

        AccessibleMediaDto result = taskMediaOperationService.upload(OWNER_ID, taskDto, file);

        assertThat(result).isSameAs(accessibleMediaDto);
        ArgumentCaptor<InitializeMediaVo> captor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        Mockito.verify(mediaOperationService).initializeMedia(captor.capture());
        InitializeMediaVo vo = captor.getValue();
        assertThat(vo.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(vo.getRelatedObjectId()).isEqualTo(TASK_ID);
        assertThat(vo.getFile()).isSameAs(file);
        assertThat(vo.getFileType()).isEqualTo(FileType.TASK_FILE);
        assertThat(vo.getMediaOwnerType()).isEqualTo(MediaOwnerType.TASK);
        assertThat(vo.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
    }

    @Test
    void should_retrieve_media_of_task_then_delete_it_with_responsible_account() {
        MediaDto mediaDto = new MediaDto();
        mediaDto.setMediaId(MEDIA_ID);
        AccessibleMediaDto deleted = new AccessibleMediaDto();
        when(mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(mediaDto);
        when(mediaOperationService.deleteMedia(Mockito.any(RemoveMediaVo.class))).thenReturn(deleted);

        AccessibleMediaDto result = taskMediaOperationService.delete("account-1", MEDIA_ID, TASK_ID);

        assertThat(result).isSameAs(deleted);
        ArgumentCaptor<RemoveMediaVo> captor = ArgumentCaptor.forClass(RemoveMediaVo.class);
        InOrder inOrder = Mockito.inOrder(mediaRetrieveService, mediaOperationService);
        inOrder.verify(mediaRetrieveService).retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, TASK_ID);
        inOrder.verify(mediaOperationService).deleteMedia(captor.capture());
        assertThat(captor.getValue().getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(captor.getValue().getResponsibleAccountId()).isEqualTo("account-1");
    }

    @Test
    void should_initialize_waiting_private_task_file_media_when_retrieving_upload_url() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        WaitingMediaResultDto waitingMediaResultDto = WaitingMediaResultDto.builder().mediaId(MEDIA_ID).build();
        when(mediaOperationService.initializeWaitingMediaAndGetPresignedUploadUrl(Mockito.any(InitializeWaitingMediaVo.class))).thenReturn(waitingMediaResultDto);

        WaitingMediaResultDto result = taskMediaOperationService.retrieveUploadUrl(OWNER_ID, taskDto, "brief.pdf", "application/pdf", 1024L);

        assertThat(result).isSameAs(waitingMediaResultDto);
        ArgumentCaptor<InitializeWaitingMediaVo> captor = ArgumentCaptor.forClass(InitializeWaitingMediaVo.class);
        Mockito.verify(mediaOperationService).initializeWaitingMediaAndGetPresignedUploadUrl(captor.capture());
        InitializeWaitingMediaVo vo = captor.getValue();
        assertThat(vo.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(vo.getRelatedObjectId()).isEqualTo(TASK_ID);
        assertThat(vo.getFileType()).isEqualTo(FileType.TASK_FILE);
        assertThat(vo.getMediaOwnerType()).isEqualTo(MediaOwnerType.TASK);
        assertThat(vo.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        assertThat(vo.getOriginalName()).isEqualTo("brief.pdf");
        assertThat(vo.getContentType()).isEqualTo("application/pdf");
        assertThat(vo.getFileSize()).isEqualTo(1024L);
    }

    @Test
    void should_mark_media_as_upload_completed() {
        taskMediaOperationService.updateTaskMediaAsCompleted(MEDIA_ID);

        Mockito.verify(mediaOperationService).updateAsUploadCompleted(MEDIA_ID);
    }

    @Test
    void should_mark_media_as_temporary_public() {
        taskMediaOperationService.updateMediaAsTemporaryPublic(MEDIA_ID);

        Mockito.verify(mediaOperationService).updateMediaAsTemporaryPublic(MEDIA_ID);
    }

    @Test
    void should_update_media_visibility() {
        taskMediaOperationService.updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PUBLIC);

        Mockito.verify(mediaOperationService).updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PUBLIC);
    }

    @Test
    void should_mark_media_as_private() {
        taskMediaOperationService.updateMediaAsPrivate(MEDIA_ID);

        Mockito.verify(mediaOperationService).updateMediaAsPrivate(MEDIA_ID);
    }
}

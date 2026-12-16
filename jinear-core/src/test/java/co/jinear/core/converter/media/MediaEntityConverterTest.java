package co.jinear.core.converter.media;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaFileUploadMethodType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.BaseInitializeMediaVo;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.model.vo.media.InitializeWaitingMediaVo;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MediaEntityConverterTest extends BaseTest {

    private static final String MEDIA_KEY = "media-key-1";
    private static final String PATH = "FILE_STORAGE/TASK/task-1/TASK_FILE/media-key-1/photo.png";

    private final MediaEntityConverter mediaEntityConverter = new MediaEntityConverter();

    @Test
    void should_map_uploaded_file_as_completed_legacy_media() {
        InitializeMediaVo vo = new InitializeMediaVo();
        fillBase(vo);
        vo.setFile(new MockMultipartFile("file", "My Photo.png", "image/png", new byte[]{1, 2, 3}));

        Media result = mediaEntityConverter.mapToEntity(vo, MEDIA_KEY, PATH, MediaFileProviderType.MINIO, MediaFileOwnershipStatusType.OWNED);

        assertThat(result.getMediaKey()).isEqualTo(MEDIA_KEY);
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getRelatedObjectId()).isEqualTo("task-1");
        assertThat(result.getMediaOwnerType()).isEqualTo(MediaOwnerType.TASK);
        assertThat(result.getFileType()).isEqualTo(FileType.TASK_FILE);
        assertThat(result.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        assertThat(result.getStoragePath()).isEqualTo(PATH);
        assertThat(result.getProviderType()).isEqualTo(MediaFileProviderType.MINIO);
        assertThat(result.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
        assertThat(result.getContentType()).isEqualTo("image/png");
        assertThat(result.getOriginalName()).isEqualTo("my-photo.png");
        assertThat(result.getSize()).isEqualTo(3L);
        assertThat(result.getUploadMethod()).isEqualTo(MediaFileUploadMethodType.LEGACY);
        assertThat(result.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.COMPLETED);
    }

    @Test
    void should_map_waiting_media_as_waiting_presigned_upload_with_a_window() {
        InitializeWaitingMediaVo vo = new InitializeWaitingMediaVo();
        fillBase(vo);
        vo.setOriginalName("report.pdf");
        vo.setContentType("application/pdf");
        vo.setFileSize(2048L);
        ZonedDateTime before = ZonedDateTime.now();

        Media result = mediaEntityConverter.mapToEntity(vo, MEDIA_KEY, PATH, MediaFileProviderType.GCLOUD);

        assertThat(result.getOriginalName()).isEqualTo("report.pdf");
        assertThat(result.getContentType()).isEqualTo("application/pdf");
        assertThat(result.getSize()).isEqualTo(2048L);
        assertThat(result.getProviderType()).isEqualTo(MediaFileProviderType.GCLOUD);
        assertThat(result.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
        assertThat(result.getUploadMethod()).isEqualTo(MediaFileUploadMethodType.PRESIGNED_URL);
        assertThat(result.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.WAITING);
        assertThat(result.getUploadWindowExpiresAt()).isAfter(before.plusMinutes(29)).isBefore(before.plusMinutes(31));
    }

    @Test
    void should_map_waiting_media_without_original_name_with_a_random_name() {
        InitializeWaitingMediaVo vo = new InitializeWaitingMediaVo();
        fillBase(vo);

        Media result = mediaEntityConverter.mapToEntity(vo, MEDIA_KEY, PATH, MediaFileProviderType.MINIO);

        assertThat(result.getOriginalName()).isNotBlank();
    }

    @Test
    void should_map_downloaded_media_as_completed_legacy_media_with_given_name_and_type() {
        BaseInitializeMediaVo vo = new BaseInitializeMediaVo();
        fillBase(vo);

        Media result = mediaEntityConverter.mapToEntity(vo, MEDIA_KEY, PATH, MediaFileProviderType.MINIO, MediaFileOwnershipStatusType.OWNED, "image/jpeg", "remote.jpg");

        assertThat(result.getContentType()).isEqualTo("image/jpeg");
        assertThat(result.getOriginalName()).isEqualTo("remote.jpg");
        assertThat(result.getUploadMethod()).isEqualTo(MediaFileUploadMethodType.LEGACY);
        assertThat(result.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.COMPLETED);
        assertThat(result.getStoragePath()).isEqualTo(PATH);
    }

    private void fillBase(BaseInitializeMediaVo vo) {
        vo.setOwnerId("owner-1");
        vo.setRelatedObjectId("task-1");
        vo.setMediaOwnerType(MediaOwnerType.TASK);
        vo.setFileType(FileType.TASK_FILE);
        vo.setVisibility(MediaVisibilityType.PRIVATE);
    }
}

package co.jinear.core.service.media.fileoperation;

import co.jinear.core.config.properties.GCloudProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.MediaInitializeResultVo;
import co.jinear.core.model.vo.media.WaitingMediaResultVo;
import co.jinear.core.system.gcloud.storage.CloudStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class GoogleCloudStorageMediaFileOperationStrategyTest extends BaseTest {

    private static final String BUCKET = "jinear-bucket";
    private static final String PATH = "FILE_STORAGE/TASK/task-1/TASK_FILE/key/photo.png";

    @Mock
    private GCloudProperties gCloudProperties;

    private GoogleCloudStorageMediaFileOperationStrategy strategy;

    private MockMultipartFile file;

    @BeforeEach
    void setUp() {
        strategy = new GoogleCloudStorageMediaFileOperationStrategy(gCloudProperties);
        file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});
    }

    @Test
    void should_report_gcloud_as_provider_type() {
        MediaFileProviderType result = strategy.getType();

        assertThat(result).isEqualTo(MediaFileProviderType.GCLOUD);
    }

    @Test
    void should_upload_private_file_without_making_it_public() {
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            MediaInitializeResultVo result = strategy.save(file, MediaVisibilityType.PRIVATE, PATH);

            assertThat(result.getBucketName()).isEqualTo(BUCKET);
            cloudStorage.verify(() -> CloudStorage.uploadObject(BUCKET, PATH, file));
            cloudStorage.verify(() -> CloudStorage.makeObjectPublic(anyString(), anyString()), never());
        }
    }

    @Test
    void should_upload_public_file_and_make_it_public() {
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            strategy.save(file, MediaVisibilityType.PUBLIC, PATH);

            cloudStorage.verify(() -> CloudStorage.uploadObject(BUCKET, PATH, file));
            cloudStorage.verify(() -> CloudStorage.makeObjectPublic(BUCKET, PATH));
        }
    }

    @Test
    void should_throw_exception_when_file_upload_fails() {
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.uploadObject(BUCKET, PATH, file)).thenThrow(new IOException("upload failed"));

            assertThatThrownBy(() -> strategy.save(file, MediaVisibilityType.PRIVATE, PATH))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_upload_from_url_and_make_public_media_public() throws Exception {
        URL url = URI.create("https://remote.example/photo.png").toURL();
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            MediaInitializeResultVo result = strategy.save(url, MediaVisibilityType.PUBLIC, PATH, "image/png");

            assertThat(result.getBucketName()).isEqualTo(BUCKET);
            cloudStorage.verify(() -> CloudStorage.uploadFromUrl(BUCKET, PATH, url, "image/png"));
            cloudStorage.verify(() -> CloudStorage.makeObjectPublic(BUCKET, PATH));
        }
    }

    @Test
    void should_throw_exception_when_upload_from_url_fails() throws Exception {
        URL url = URI.create("https://remote.example/photo.png").toURL();
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.uploadFromUrl(BUCKET, PATH, url, "image/png")).thenThrow(new IOException("download failed"));

            assertThatThrownBy(() -> strategy.save(url, MediaVisibilityType.PRIVATE, PATH, "image/png"))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_presign_upload_url_with_bucket() throws Exception {
        URL signedUrl = URI.create("https://signed.example/put").toURL();
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);
        when(gCloudProperties.getSignedUrlDuration()).thenReturn(30L);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.generateV4PutSignedUrl(BUCKET, PATH, "image/png", 30L, 3L)).thenReturn(signedUrl);

            WaitingMediaResultVo result = strategy.presignUrl(PATH, "image/png", MediaVisibilityType.PRIVATE, 3L);

            assertThat(result.getPresignedUrl()).isEqualTo(signedUrl);
            assertThat(result.getBucketName()).isEqualTo(BUCKET);
        }
    }

    @Test
    void should_expire_upload_window_after_the_signed_url_duration_in_minutes() throws Exception {
        URL signedUrl = URI.create("https://signed.example/put").toURL();
        when(gCloudProperties.getBucketName()).thenReturn(BUCKET);
        when(gCloudProperties.getSignedUrlDuration()).thenReturn(30L);
        ZonedDateTime before = ZonedDateTime.now();

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.generateV4PutSignedUrl(BUCKET, PATH, "image/png", 30L, 3L)).thenReturn(signedUrl);

            WaitingMediaResultVo result = strategy.presignUrl(PATH, "image/png", MediaVisibilityType.PRIVATE, 3L);

            assertThat(result.getUploadWindowExpiresAt()).isAfter(before.plusMinutes(29)).isBefore(before.plusMinutes(31));
        }
    }

    @Test
    void should_generate_presigned_download_url() throws Exception {
        URL signedUrl = URI.create("https://signed.example/get").toURL();
        when(gCloudProperties.getSignedUrlDuration()).thenReturn(60000L);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.generateV4GetSignedUrl(BUCKET, PATH, 60000L)).thenReturn(signedUrl);

            URL result = strategy.generatePresignedDownloadUrl(BUCKET, PATH);

            assertThat(result).isEqualTo(signedUrl);
        }
    }

    @Test
    void should_throw_exception_when_download_url_cannot_be_generated() {
        when(gCloudProperties.getSignedUrlDuration()).thenReturn(60000L);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.generateV4GetSignedUrl(BUCKET, PATH, 60000L)).thenThrow(new IllegalStateException("no credentials"));

            assertThatThrownBy(() -> strategy.generatePresignedDownloadUrl(BUCKET, PATH))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_generate_presigned_download_url_with_content_disposition() throws Exception {
        URL signedUrl = URI.create("https://signed.example/get-attachment").toURL();
        when(gCloudProperties.getSignedUrlDuration()).thenReturn(60000L);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.generateV4GetSignedUrlWithContentDisposition(BUCKET, PATH, 60000L, "attachment")).thenReturn(signedUrl);

            URL result = strategy.generatePresignedDownloadUrlWithContentDisposition(BUCKET, PATH, "attachment");

            assertThat(result).isEqualTo(signedUrl);
        }
    }

    @Test
    void should_throw_exception_when_download_url_with_content_disposition_cannot_be_generated() {
        when(gCloudProperties.getSignedUrlDuration()).thenReturn(60000L);

        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.generateV4GetSignedUrlWithContentDisposition(BUCKET, PATH, 60000L, "attachment")).thenThrow(new IllegalStateException("no credentials"));

            assertThatThrownBy(() -> strategy.generatePresignedDownloadUrlWithContentDisposition(BUCKET, PATH, "attachment"))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_report_object_existence_from_cloud_storage() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.doesObjectExists(BUCKET, PATH)).thenReturn(true);

            boolean result = strategy.doesObjectExists(BUCKET, PATH);

            assertThat(result).isTrue();
        }
    }

    @Test
    void should_remove_object_from_cloud_storage() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            strategy.remove(BUCKET, PATH);

            cloudStorage.verify(() -> CloudStorage.deleteObject(BUCKET, PATH));
        }
    }

    @Test
    void should_throw_exception_when_remove_fails() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.deleteObject(BUCKET, PATH)).thenThrow(new IllegalStateException("denied"));

            assertThatThrownBy(() -> strategy.remove(BUCKET, PATH))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_make_object_public_and_keep_the_bucket() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            String result = strategy.makePublic(BUCKET, PATH);

            assertThat(result).isEqualTo(BUCKET);
            cloudStorage.verify(() -> CloudStorage.makeObjectPublic(BUCKET, PATH));
        }
    }

    @Test
    void should_throw_exception_when_make_public_fails() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.makeObjectPublic(BUCKET, PATH)).thenThrow(new IllegalStateException("denied"));

            assertThatThrownBy(() -> strategy.makePublic(BUCKET, PATH))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_make_object_private_and_keep_the_bucket() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            String result = strategy.makePrivate(BUCKET, PATH);

            assertThat(result).isEqualTo(BUCKET);
            cloudStorage.verify(() -> CloudStorage.makeObjectPrivate(BUCKET, PATH));
        }
    }

    @Test
    void should_throw_exception_when_make_private_fails() {
        try (MockedStatic<CloudStorage> cloudStorage = mockStatic(CloudStorage.class)) {
            cloudStorage.when(() -> CloudStorage.makeObjectPrivate(BUCKET, PATH)).thenThrow(new IllegalStateException("denied"));

            assertThatThrownBy(() -> strategy.makePrivate(BUCKET, PATH))
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Test
    void should_build_full_path_from_base_path_bucket_and_storage_path() {
        when(gCloudProperties.getCloudStorageBasePath()).thenReturn("https://storage.example/");

        String result = strategy.getFullPath(BUCKET, MediaOwnerType.TASK, "task-1", FileType.TASK_FILE, "key", "photo.png");

        assertThat(result).isEqualTo("https://storage.example/jinear-bucket/FILE_STORAGE/TASK/task-1/TASK_FILE/key/photo.png");
    }
}

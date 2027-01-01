package co.jinear.core.service.media.fileoperation;

import co.jinear.core.config.properties.MinIoProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.MediaInitializeResultVo;
import co.jinear.core.model.vo.media.WaitingMediaResultVo;
import io.minio.BucketExistsArgs;
import io.minio.CopyObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockMultipartFile;

import java.net.URL;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MinIOMediaFileOperationStrategyTest extends BaseTest {

    private static final String PRIVATE_BUCKET = "private-bucket";
    private static final String PUBLIC_BUCKET = "public-bucket";
    private static final String PATH = "FILE_STORAGE/TASK/task-1/TASK_FILE/key/photo.png";

    @Mock
    private MinIoProperties minIoProperties;
    @Mock
    private MinioClient minioClient;
    @Mock
    private MinioClient presignClient;
    @Mock
    private ErrorResponseException errorResponseException;
    @Mock
    private ErrorResponse errorResponse;

    private MockedStatic<MinioClient> minioClientStatic;
    private MinioClient.Builder builder;
    private MinIOMediaFileOperationStrategy strategy;

    @BeforeEach
    void setUp() throws Exception {
        builder = mock(MinioClient.Builder.class, RETURNS_SELF);
        when(builder.build()).thenReturn(minioClient, presignClient);
        minioClientStatic = mockStatic(MinioClient.class);
        minioClientStatic.when(MinioClient::builder).thenReturn(builder);
        when(minIoProperties.getEndpoint()).thenReturn("http://minio:9000");
        when(minIoProperties.getBasePath()).thenReturn("https://files.example/");
        when(minIoProperties.getKey()).thenReturn("key");
        when(minIoProperties.getSecret()).thenReturn("secret");
        when(minIoProperties.getPublicBucketName()).thenReturn(PUBLIC_BUCKET);
        when(minIoProperties.getPrivateBucketName()).thenReturn(PRIVATE_BUCKET);
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);
        strategy = new MinIOMediaFileOperationStrategy(minIoProperties);
    }

    @AfterEach
    void closeStatic() {
        minioClientStatic.close();
    }

    @Test
    void should_report_minio_as_provider_type() {
        MediaFileProviderType result = strategy.getType();

        assertThat(result).isEqualTo(MediaFileProviderType.MINIO);
    }

    @Test
    void should_create_missing_buckets_and_give_the_public_one_a_read_policy() throws Exception {
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
        when(builder.build()).thenReturn(minioClient, presignClient);

        new MinIOMediaFileOperationStrategy(minIoProperties);

        verify(minioClient, times(2)).makeBucket(any(MakeBucketArgs.class));
        verify(minioClient).setBucketPolicy(any(SetBucketPolicyArgs.class));
    }

    @Test
    void should_not_create_buckets_that_exist() throws Exception {
        verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(minioClient, never()).setBucketPolicy(any(SetBucketPolicyArgs.class));
    }

    @Test
    void should_store_private_file_in_the_private_bucket() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});

        MediaInitializeResultVo result = strategy.save(file, MediaVisibilityType.PRIVATE, PATH);

        assertThat(result.getBucketName()).isEqualTo(PRIVATE_BUCKET);
        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    void should_store_public_file_in_the_public_bucket() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});

        MediaInitializeResultVo result = strategy.save(file, MediaVisibilityType.PUBLIC, PATH);

        assertThat(result.getBucketName()).isEqualTo(PUBLIC_BUCKET);
    }

    @Test
    void should_throw_exception_when_storing_a_file_fails() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3});
        when(minioClient.putObject(any(PutObjectArgs.class))).thenThrow(new IllegalStateException("minio down"));

        assertThatThrownBy(() -> strategy.save(file, MediaVisibilityType.PRIVATE, PATH))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_presign_upload_url_against_the_bucket_of_the_visibility() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(30);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenReturn("https://files.example/private-bucket/object?sig=1");

        WaitingMediaResultVo result = strategy.presignUrl(PATH, "image/png", MediaVisibilityType.PRIVATE, 3L);

        assertThat(result.getBucketName()).isEqualTo(PRIVATE_BUCKET);
        assertThat(result.getPresignedUrl()).isEqualTo(new URL("https://files.example/private-bucket/object?sig=1"));
    }

    @Test
    void should_presign_upload_url_against_the_public_bucket_for_public_visibility() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(30);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenReturn("https://files.example/public-bucket/object?sig=1");

        WaitingMediaResultVo result = strategy.presignUrl(PATH, "image/png", MediaVisibilityType.PUBLIC, 3L);

        assertThat(result.getBucketName()).isEqualTo(PUBLIC_BUCKET);
    }

    @Test
    void should_expire_upload_window_after_the_signed_url_duration_in_minutes() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(30);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenReturn("https://files.example/private-bucket/object?sig=1");
        ZonedDateTime before = ZonedDateTime.now();

        WaitingMediaResultVo result = strategy.presignUrl(PATH, "image/png", MediaVisibilityType.PRIVATE, 3L);

        assertThat(result.getUploadWindowExpiresAt()).isAfter(before.plusMinutes(29)).isBefore(before.plusMinutes(31));
    }

    @Test
    void should_throw_exception_when_presigning_fails() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(30);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenThrow(new IllegalStateException("bad config"));

        assertThatThrownBy(() -> strategy.presignUrl(PATH, "image/png", MediaVisibilityType.PRIVATE, 3L))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_generate_presigned_download_url() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(10);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenReturn("https://files.example/private-bucket/object?sig=2");

        URL result = strategy.generatePresignedDownloadUrl(PRIVATE_BUCKET, PATH);

        assertThat(result).isEqualTo(new URL("https://files.example/private-bucket/object?sig=2"));
    }

    @Test
    void should_throw_exception_when_download_url_cannot_be_generated() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(10);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenThrow(new IllegalStateException("bad config"));

        assertThatThrownBy(() -> strategy.generatePresignedDownloadUrl(PRIVATE_BUCKET, PATH))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_ask_storage_for_the_content_disposition_in_the_presigned_download_url() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(10);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenReturn("https://files.example/private-bucket/object?sig=3");

        URL result = strategy.generatePresignedDownloadUrlWithContentDisposition(PRIVATE_BUCKET, PATH, "attachment; filename=\"photo.png\"");

        ArgumentCaptor<GetPresignedObjectUrlArgs> argsCaptor = ArgumentCaptor.forClass(GetPresignedObjectUrlArgs.class);
        verify(presignClient).getPresignedObjectUrl(argsCaptor.capture());
        assertThat(argsCaptor.getValue().extraQueryParams().get("response-content-disposition")).containsExactly("attachment; filename=\"photo.png\"");
        assertThat(result).isEqualTo(new URL("https://files.example/private-bucket/object?sig=3"));
    }

    @Test
    void should_throw_exception_when_download_url_with_content_disposition_cannot_be_generated() throws Exception {
        when(minIoProperties.getSignedUrlDuration()).thenReturn(10);
        when(presignClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class))).thenThrow(new IllegalStateException("bad config"));

        assertThatThrownBy(() -> strategy.generatePresignedDownloadUrlWithContentDisposition(PRIVATE_BUCKET, PATH, "attachment"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_report_object_exists_when_stat_succeeds() {
        boolean result = strategy.doesObjectExists(PRIVATE_BUCKET, PATH);

        assertThat(result).isTrue();
    }

    @Test
    void should_report_object_missing_when_minio_answers_no_such_key() throws Exception {
        when(errorResponse.code()).thenReturn("NoSuchKey");
        when(errorResponseException.errorResponse()).thenReturn(errorResponse);
        when(minioClient.statObject(any(StatObjectArgs.class))).thenThrow(errorResponseException);

        boolean result = strategy.doesObjectExists(PRIVATE_BUCKET, PATH);

        assertThat(result).isFalse();
    }

    @Test
    void should_report_object_exists_when_minio_answers_another_error_code() throws Exception {
        when(errorResponse.code()).thenReturn("AccessDenied");
        when(errorResponseException.errorResponse()).thenReturn(errorResponse);
        when(minioClient.statObject(any(StatObjectArgs.class))).thenThrow(errorResponseException);

        boolean result = strategy.doesObjectExists(PRIVATE_BUCKET, PATH);

        assertThat(result).isTrue();
    }

    @Test
    void should_throw_exception_when_stat_fails_unexpectedly() throws Exception {
        when(minioClient.statObject(any(StatObjectArgs.class))).thenThrow(new IllegalStateException("minio down"));

        assertThatThrownBy(() -> strategy.doesObjectExists(PRIVATE_BUCKET, PATH))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_remove_object() throws Exception {
        strategy.remove(PRIVATE_BUCKET, PATH);

        verify(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void should_throw_exception_when_remove_fails() throws Exception {
        doThrow(new IllegalStateException("minio down")).when(minioClient).removeObject(any(RemoveObjectArgs.class));

        assertThatThrownBy(() -> strategy.remove(PRIVATE_BUCKET, PATH))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_copy_private_object_to_public_bucket_and_remove_the_source() throws Exception {
        String result = strategy.makePublic(PRIVATE_BUCKET, PATH);

        assertThat(result).isEqualTo(PUBLIC_BUCKET);
        verify(minioClient).copyObject(any(CopyObjectArgs.class));
        verify(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void should_throw_exception_and_keep_the_source_when_copy_to_other_bucket_fails() throws Exception {
        doThrow(new IllegalStateException("minio down")).when(minioClient).copyObject(any(CopyObjectArgs.class));

        assertThatThrownBy(() -> strategy.makePrivate(PUBLIC_BUCKET, PATH))
                .isInstanceOf(BusinessException.class);

        verify(minioClient, never()).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void should_keep_object_that_is_already_public() throws Exception {
        String result = strategy.makePublic(PUBLIC_BUCKET, PATH);

        assertThat(result).isEqualTo(PUBLIC_BUCKET);
        verify(minioClient, never()).copyObject(any(CopyObjectArgs.class));
    }

    @Test
    void should_copy_public_object_to_private_bucket_and_remove_the_source() throws Exception {
        String result = strategy.makePrivate(PUBLIC_BUCKET, PATH);

        assertThat(result).isEqualTo(PRIVATE_BUCKET);
        verify(minioClient).copyObject(any(CopyObjectArgs.class));
        verify(minioClient).removeObject(any(RemoveObjectArgs.class));
    }

    @Test
    void should_keep_object_that_is_already_private() throws Exception {
        String result = strategy.makePrivate(PRIVATE_BUCKET, PATH);

        assertThat(result).isEqualTo(PRIVATE_BUCKET);
        verify(minioClient, never()).copyObject(any(CopyObjectArgs.class));
    }

    @Test
    void should_build_full_path_from_base_path_bucket_and_storage_path() {
        String result = strategy.getFullPath(PUBLIC_BUCKET, MediaOwnerType.TASK, "task-1", FileType.TASK_FILE, "key", "photo.png");

        assertThat(result).isEqualTo("https://files.example/public-bucket/FILE_STORAGE/TASK/task-1/TASK_FILE/key/photo.png");
    }
}

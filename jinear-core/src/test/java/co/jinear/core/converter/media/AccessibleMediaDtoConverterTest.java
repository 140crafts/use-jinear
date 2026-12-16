package co.jinear.core.converter.media;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.service.media.fileoperation.MediaFileOperationServiceFactory;
import co.jinear.core.service.media.fileoperation.MediaFileOperationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class AccessibleMediaDtoConverterTest extends BaseTest {

    private static final String MEDIA_ID = "media-1";
    private static final String MEDIA_KEY = "media-key-1";
    private static final String OWNER_ID = "owner-1";
    private static final String RELATED_OBJECT_ID = "task-1";
    private static final String BUCKET_NAME = "bucket-1";
    private static final String ORIGINAL_NAME = "photo.png";
    private static final String CONTENT_TYPE = "image/png";
    private static final String PASSIVE_ID = "passive-1";
    private static final String STORED_PATH_OF_ENTITY = "stored/path/of/entity.png";
    private static final String FULL_PATH = "https://storage.example/bucket-1/FILE_STORAGE/TASK/task-1/TASK_FILE/media-key-1/photo.png";

    @Mock
    private MediaFileOperationServiceFactory mediaFileOperationServiceFactory;
    @Mock
    private MediaFileOperationStrategy mediaFileOperationStrategy;

    private AccessibleMediaDtoConverter accessibleMediaDtoConverter;

    @BeforeEach
    void setUp() {
        accessibleMediaDtoConverter = new AccessibleMediaDtoConverterImpl();
        ReflectionTestUtils.setField(accessibleMediaDtoConverter, "mediaFileOperationServiceFactory", mediaFileOperationServiceFactory);
    }

    @Test
    void should_map_every_field_with_generated_storage_path_and_full_path() {
        Date createdDate = new Date(1_000L);
        Media media = media();
        media.setCreatedDate(createdDate);
        media.setPassiveId(PASSIVE_ID);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.GCLOUD)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.getFullPath(BUCKET_NAME, MediaOwnerType.TASK, RELATED_OBJECT_ID, FileType.TASK_FILE, MEDIA_KEY, ORIGINAL_NAME)).thenReturn(FULL_PATH);

        AccessibleMediaDto result = accessibleMediaDtoConverter.mapToAccessibleMediaDto(media);

        assertThat(result.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(result.getMediaKey()).isEqualTo(MEDIA_KEY);
        assertThat(result.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(result.getRelatedObjectId()).isEqualTo(RELATED_OBJECT_ID);
        assertThat(result.getMediaOwnerType()).isEqualTo(MediaOwnerType.TASK);
        assertThat(result.getFileType()).isEqualTo(FileType.TASK_FILE);
        assertThat(result.getBucketName()).isEqualTo(BUCKET_NAME);
        assertThat(result.getOriginalName()).isEqualTo(ORIGINAL_NAME);
        assertThat(result.getSize()).isEqualTo(2048L);
        assertThat(result.getContentType()).isEqualTo(CONTENT_TYPE);
        assertThat(result.getProviderType()).isEqualTo(MediaFileProviderType.GCLOUD);
        assertThat(result.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(result.getUrl()).isEqualTo(FULL_PATH);
        assertThat(result.getStoragePath()).isEqualTo(String.join(File.separator, "FILE_STORAGE", "TASK", RELATED_OBJECT_ID, "TASK_FILE", MEDIA_KEY, ORIGINAL_NAME));
    }

    @Test
    void should_generate_storage_path_without_file_name_when_original_name_is_missing() {
        Media media = media();
        media.setOriginalName(null);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.GCLOUD)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.getFullPath(BUCKET_NAME, MediaOwnerType.TASK, RELATED_OBJECT_ID, FileType.TASK_FILE, MEDIA_KEY, null)).thenReturn(FULL_PATH);

        AccessibleMediaDto result = accessibleMediaDtoConverter.mapToAccessibleMediaDto(media);

        assertThat(result.getStoragePath()).isEqualTo(String.join(File.separator, "FILE_STORAGE", "TASK", RELATED_OBJECT_ID, "TASK_FILE", MEDIA_KEY));
    }

    @Test
    void should_fail_when_the_provider_has_no_strategy() {
        Media media = media();
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.GCLOUD)).thenThrow(new BusinessException());

        assertThatThrownBy(() -> accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).isInstanceOf(BusinessException.class);
    }

    @Test
    void should_map_null_media_to_null() {
        AccessibleMediaDto result = accessibleMediaDtoConverter.mapToAccessibleMediaDto(null);

        assertThat(result).isNull();
    }

    private Media media() {
        Media media = new Media();
        media.setMediaId(MEDIA_ID);
        media.setMediaKey(MEDIA_KEY);
        media.setOwnerId(OWNER_ID);
        media.setRelatedObjectId(RELATED_OBJECT_ID);
        media.setMediaOwnerType(MediaOwnerType.TASK);
        media.setFileType(FileType.TASK_FILE);
        media.setBucketName(BUCKET_NAME);
        media.setStoragePath(STORED_PATH_OF_ENTITY);
        media.setOriginalName(ORIGINAL_NAME);
        media.setSize(2048L);
        media.setContentType(CONTENT_TYPE);
        media.setProviderType(MediaFileProviderType.GCLOUD);
        media.setVisibility(MediaVisibilityType.PUBLIC);
        return media;
    }
}

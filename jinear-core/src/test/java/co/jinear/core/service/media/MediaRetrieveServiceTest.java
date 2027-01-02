package co.jinear.core.service.media;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.media.MediaDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaFileUploadMethodType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.repository.MediaRepository;
import co.jinear.core.service.media.fileoperation.MediaFileOperationServiceFactory;
import co.jinear.core.service.media.fileoperation.MediaFileOperationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;

import java.net.URI;
import java.net.URL;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MediaRetrieveServiceTest extends BaseTest {

    private static final String MEDIA_ID = "media-1";
    private static final String RELATED_OBJECT_ID = "account-1";
    private static final String MEDIA_KEY = "media-key-1";
    private static final String BUCKET_NAME = "bucket-1";
    private static final String ORIGINAL_NAME = "photo.png";
    private static final String STORAGE_PATH = "FILE_STORAGE/USER/account-1/PROFILE_PIC/media-key-1/photo.png";
    private static final String FULL_PATH = "https://storage.example/bucket-1/FILE_STORAGE/USER/account-1/PROFILE_PIC/media-key-1/photo.png";

    @Mock
    private MediaRepository mediaRepository;
    @Mock
    private MediaDtoConverter mediaDtoConverter;
    @Mock
    private AccessibleMediaDtoConverter accessibleMediaDtoConverter;
    @Mock
    private MediaFileOperationServiceFactory mediaFileOperationServiceFactory;
    @Mock
    private MediaFileOperationStrategy mediaFileOperationStrategy;

    private MediaRetrieveService mediaRetrieveService;

    @BeforeEach
    void setUp() {
        mediaRetrieveService = new MediaRetrieveService(
                mediaRepository,
                mediaDtoConverter,
                accessibleMediaDtoConverter,
                mediaFileOperationServiceFactory
        );
    }

    @Test
    void should_retrieve_the_latest_profile_picture() {
        Media media = new Media();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaRepository.findFirstByRelatedObjectIdAndFileTypeAndPassiveIdIsNullOrderByCreatedDateDesc(RELATED_OBJECT_ID, FileType.PROFILE_PIC)).thenReturn(Optional.of(media));
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        Optional<AccessibleMediaDto> result = mediaRetrieveService.retrieveProfilePictureOptional(RELATED_OBJECT_ID);

        assertThat(result).containsSame(accessibleMediaDto);
    }

    @Test
    void should_return_empty_when_there_is_no_profile_picture() {
        when(mediaRepository.findFirstByRelatedObjectIdAndFileTypeAndPassiveIdIsNullOrderByCreatedDateDesc(RELATED_OBJECT_ID, FileType.PROFILE_PIC)).thenReturn(Optional.empty());

        Optional<AccessibleMediaDto> result = mediaRetrieveService.retrieveProfilePictureOptional(RELATED_OBJECT_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_accessible_media_by_related_object_and_file_type() {
        Media media = new Media();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaRepository.findFirstByRelatedObjectIdAndFileTypeAndPassiveIdIsNullOrderByCreatedDateDesc(RELATED_OBJECT_ID, FileType.TASK_FILE)).thenReturn(Optional.of(media));
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        Optional<AccessibleMediaDto> result = mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(RELATED_OBJECT_ID, FileType.TASK_FILE);

        assertThat(result).containsSame(accessibleMediaDto);
    }

    @Test
    void should_retrieve_completed_media_by_id_and_related_object() {
        Media media = new Media();
        MediaDto mediaDto = new MediaDto();
        when(mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(Optional.of(media));
        when(mediaDtoConverter.map(media)).thenReturn(mediaDto);

        MediaDto result = mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, RELATED_OBJECT_ID);

        assertThat(result).isSameAs(mediaDto);
    }

    @Test
    void should_throw_not_found_when_completed_media_does_not_exist() {
        when(mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, RELATED_OBJECT_ID)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_accessible_media_with_the_given_upload_status() {
        Media media = new Media();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.WAITING)).thenReturn(Optional.of(media));
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        AccessibleMediaDto result = mediaRetrieveService.retrieveAccessibleMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.WAITING);

        assertThat(result).isSameAs(accessibleMediaDto);
    }

    @Test
    void should_throw_not_found_when_accessible_media_with_the_status_does_not_exist() {
        when(mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.WAITING)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaRetrieveService.retrieveAccessibleMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.WAITING)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_all_completed_media_of_related_object_by_file_type() {
        Media firstMedia = new Media();
        Media secondMedia = new Media();
        MediaDto firstMediaDto = new MediaDto();
        MediaDto secondMediaDto = new MediaDto();
        when(mediaRepository.findAllByRelatedObjectIdAndFileTypeAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateAsc(RELATED_OBJECT_ID, FileType.TASK_FILE, MediaFileUploadStatusType.COMPLETED)).thenReturn(List.of(firstMedia, secondMedia));
        when(mediaDtoConverter.map(firstMedia)).thenReturn(firstMediaDto);
        when(mediaDtoConverter.map(secondMedia)).thenReturn(secondMediaDto);

        List<MediaDto> result = mediaRetrieveService.retrieveAllByRelatedObject(RELATED_OBJECT_ID, FileType.TASK_FILE);

        assertThat(result).containsExactly(firstMediaDto, secondMediaDto);
    }

    @Test
    void should_retrieve_public_download_link_from_the_strategy_of_the_provider() {
        AccessibleMediaDto accessibleMediaDto = accessibleMediaDto();
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.getFullPath(BUCKET_NAME, MediaOwnerType.USER, RELATED_OBJECT_ID, FileType.PROFILE_PIC, MEDIA_KEY, ORIGINAL_NAME)).thenReturn(FULL_PATH);

        String result = mediaRetrieveService.retrievePublicDownloadLink(accessibleMediaDto);

        assertThat(result).isEqualTo(FULL_PATH);
    }

    @Test
    void should_retrieve_presigned_public_download_link_from_the_strategy_of_the_provider() throws Exception {
        AccessibleMediaDto accessibleMediaDto = accessibleMediaDto();
        URL presignedUrl = URI.create("https://storage.example/signed").toURL();
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.generatePresignedDownloadUrl(BUCKET_NAME, STORAGE_PATH)).thenReturn(presignedUrl);

        URL result = mediaRetrieveService.retrievePresignedPublicDownloadLink(accessibleMediaDto);

        assertThat(result).isSameAs(presignedUrl);
    }

    @Test
    void should_keep_turkish_characters_and_quotes_of_the_file_name_in_the_link_that_saves_file() throws Exception {
        String fileName = "Şöför \"ğüı\" raporu.pdf";
        AccessibleMediaDto accessibleMediaDto = accessibleMediaDto();
        accessibleMediaDto.setOriginalName(fileName);
        URL presignedUrl = URI.create("https://storage.example/signed").toURL();
        ArgumentCaptor<String> contentDispositionCaptor = ArgumentCaptor.forClass(String.class);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.generatePresignedDownloadUrlWithContentDisposition(eq(BUCKET_NAME), eq(STORAGE_PATH), contentDispositionCaptor.capture())).thenReturn(presignedUrl);

        URL result = mediaRetrieveService.retrievePresignedDownloadLinkThatSavesFile(accessibleMediaDto);

        assertThat(result).isSameAs(presignedUrl);
        String contentDispositionValue = contentDispositionCaptor.getValue();
        ContentDisposition contentDisposition = ContentDisposition.parse(contentDispositionValue);
        assertThat(contentDispositionValue).isASCII();
        assertThat(contentDisposition.isAttachment()).isTrue();
        assertThat(contentDisposition.getFilename()).isEqualTo(fileName);
    }

    @Test
    void should_retrieve_link_that_saves_file_without_a_file_name_when_media_has_no_original_name() throws Exception {
        AccessibleMediaDto accessibleMediaDto = accessibleMediaDto();
        accessibleMediaDto.setOriginalName(null);
        URL presignedUrl = URI.create("https://storage.example/signed").toURL();
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.generatePresignedDownloadUrlWithContentDisposition(BUCKET_NAME, STORAGE_PATH, "attachment")).thenReturn(presignedUrl);

        URL result = mediaRetrieveService.retrievePresignedDownloadLinkThatSavesFile(accessibleMediaDto);

        assertThat(result).isSameAs(presignedUrl);
    }

    @Test
    void should_retrieve_ids_of_temporary_public_media_that_expired() {
        Media expiredMedia = new Media();
        expiredMedia.setMediaId(MEDIA_ID);
        Media otherExpiredMedia = new Media();
        otherExpiredMedia.setMediaId("media-2");
        ArgumentCaptor<ZonedDateTime> nowCaptor = ArgumentCaptor.forClass(ZonedDateTime.class);
        ZonedDateTime before = ZonedDateTime.now();
        when(mediaRepository.findAllByVisibilityAndPublicUntilBeforeAndPassiveIdIsNull(any(MediaVisibilityType.class), any(ZonedDateTime.class))).thenReturn(List.of(expiredMedia, otherExpiredMedia));

        List<String> result = mediaRetrieveService.retrieveAllTemporaryPublicAndExpired();

        verify(mediaRepository).findAllByVisibilityAndPublicUntilBeforeAndPassiveIdIsNull(any(MediaVisibilityType.class), nowCaptor.capture());
        assertThat(result).containsExactly(MEDIA_ID, "media-2");
        assertThat(nowCaptor.getValue()).isBetween(before, ZonedDateTime.now());
    }

    @Test
    void should_query_expired_media_with_temp_public_visibility() {
        ArgumentCaptor<MediaVisibilityType> visibilityCaptor = ArgumentCaptor.forClass(MediaVisibilityType.class);
        when(mediaRepository.findAllByVisibilityAndPublicUntilBeforeAndPassiveIdIsNull(any(MediaVisibilityType.class), any(ZonedDateTime.class))).thenReturn(List.of());

        List<String> result = mediaRetrieveService.retrieveAllTemporaryPublicAndExpired();

        verify(mediaRepository).findAllByVisibilityAndPublicUntilBeforeAndPassiveIdIsNull(visibilityCaptor.capture(), any(ZonedDateTime.class));
        assertThat(visibilityCaptor.getValue()).isEqualTo(MediaVisibilityType.TEMP_PUBLIC);
        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_passive_media_too_when_passive_is_included() {
        Media media = new Media();
        MediaDto mediaDto = new MediaDto();
        when(mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatus(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(Optional.of(media));
        when(mediaDtoConverter.map(media)).thenReturn(mediaDto);

        MediaDto result = mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectIdIncludingPassive(MEDIA_ID, RELATED_OBJECT_ID);

        assertThat(result).isSameAs(mediaDto);
    }

    @Test
    void should_throw_not_found_when_media_including_passive_does_not_exist() {
        when(mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatus(MEDIA_ID, RELATED_OBJECT_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectIdIncludingPassive(MEDIA_ID, RELATED_OBJECT_ID)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_entity_by_related_object_and_media_key() {
        Media media = new Media();
        when(mediaRepository.findFirstByRelatedObjectIdAndMediaKeyAndPassiveIdIsNull(RELATED_OBJECT_ID, MEDIA_KEY)).thenReturn(Optional.of(media));

        Optional<Media> result = mediaRetrieveService.retrieveEntityWithRelatedObjectIdAndMediaKey(RELATED_OBJECT_ID, MEDIA_KEY);

        assertThat(result).containsSame(media);
    }

    @Test
    void should_check_that_media_is_related_with_the_related_object() {
        when(mediaRepository.existsByMediaIdAndRelatedObjectIdAndPassiveIdIsNull(MEDIA_ID, RELATED_OBJECT_ID)).thenReturn(true);
        when(mediaRepository.existsByMediaIdAndRelatedObjectIdAndPassiveIdIsNull(MEDIA_ID, "other-object")).thenReturn(false);

        boolean related = mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, RELATED_OBJECT_ID);
        boolean unrelated = mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, "other-object");

        assertThat(related).isTrue();
        assertThat(unrelated).isFalse();
    }

    @Test
    void should_check_that_the_file_of_media_is_in_storage_with_the_strategy_of_its_provider() {
        Media media = waitingMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.doesObjectExists(BUCKET_NAME, STORAGE_PATH)).thenReturn(true);

        boolean isInStorage = mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID);

        assertThat(isInStorage).isTrue();
    }

    @Test
    void should_report_that_the_file_of_media_is_not_in_storage() {
        Media media = waitingMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(mediaFileOperationStrategy);
        when(mediaFileOperationStrategy.doesObjectExists(BUCKET_NAME, STORAGE_PATH)).thenReturn(false);

        boolean isInStorage = mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID);

        assertThat(isInStorage).isFalse();
    }

    @Test
    void should_throw_not_found_when_checking_storage_for_media_that_does_not_exist() {
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(mediaFileOperationServiceFactory);
    }

    @Test
    void should_retrieve_the_first_hundred_presigned_uploads_that_are_waiting() {
        Page<Media> waitingPage = new PageImpl<>(List.of(new Media()));
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        when(mediaRepository.findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(any(MediaFileUploadMethodType.class), any(MediaFileUploadStatusType.class), any(Pageable.class))).thenReturn(waitingPage);

        Page<Media> result = mediaRetrieveService.retrieveWaitingForUploadMedia();

        verify(mediaRepository).findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(any(MediaFileUploadMethodType.class), any(MediaFileUploadStatusType.class), pageableCaptor.capture());
        assertThat(result).isSameAs(waitingPage);
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void should_query_waiting_uploads_by_presigned_url_method_and_waiting_status() {
        ArgumentCaptor<MediaFileUploadMethodType> methodCaptor = ArgumentCaptor.forClass(MediaFileUploadMethodType.class);
        ArgumentCaptor<MediaFileUploadStatusType> statusCaptor = ArgumentCaptor.forClass(MediaFileUploadStatusType.class);
        when(mediaRepository.findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(any(MediaFileUploadMethodType.class), any(MediaFileUploadStatusType.class), any(Pageable.class))).thenReturn(Page.empty());

        Page<Media> result = mediaRetrieveService.retrieveWaitingForUploadMedia();

        verify(mediaRepository).findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(methodCaptor.capture(), statusCaptor.capture(), any(Pageable.class));
        assertThat(methodCaptor.getValue()).isEqualTo(MediaFileUploadMethodType.PRESIGNED_URL);
        assertThat(statusCaptor.getValue()).isEqualTo(MediaFileUploadStatusType.WAITING);
        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_all_completed_accessible_media_of_related_objects_by_file_types() {
        Media media = new Media();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        List<String> relatedObjectIds = List.of(RELATED_OBJECT_ID, "account-2");
        List<FileType> fileTypes = List.of(FileType.PROFILE_PIC, FileType.TASK_FILE);
        when(mediaRepository.findAllByRelatedObjectIdInAndFileTypeInAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateAsc(relatedObjectIds, fileTypes, MediaFileUploadStatusType.COMPLETED)).thenReturn(List.of(media));
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        List<AccessibleMediaDto> result = mediaRetrieveService.retrieveAllByRelatedObjectIds(relatedObjectIds, fileTypes);

        assertThat(result).containsExactly(accessibleMediaDto);
    }

    private AccessibleMediaDto accessibleMediaDto() {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setProviderType(MediaFileProviderType.MINIO);
        accessibleMediaDto.setBucketName(BUCKET_NAME);
        accessibleMediaDto.setMediaOwnerType(MediaOwnerType.USER);
        accessibleMediaDto.setRelatedObjectId(RELATED_OBJECT_ID);
        accessibleMediaDto.setFileType(FileType.PROFILE_PIC);
        accessibleMediaDto.setMediaKey(MEDIA_KEY);
        accessibleMediaDto.setOriginalName(ORIGINAL_NAME);
        accessibleMediaDto.setStoragePath(STORAGE_PATH);
        return accessibleMediaDto;
    }

    private Media waitingMedia() {
        Media media = new Media();
        media.setMediaId(MEDIA_ID);
        media.setProviderType(MediaFileProviderType.MINIO);
        media.setBucketName(BUCKET_NAME);
        media.setStoragePath(STORAGE_PATH);
        media.setUploadStatus(MediaFileUploadStatusType.WAITING);
        return media;
    }
}

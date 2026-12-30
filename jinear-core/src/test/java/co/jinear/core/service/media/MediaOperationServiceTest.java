package co.jinear.core.service.media;

import co.jinear.core.config.properties.FileStorageProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.media.MediaEntityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.model.vo.media.InitializeWaitingMediaVo;
import co.jinear.core.model.vo.media.MediaInitializeResultVo;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.model.vo.media.WaitingMediaResultVo;
import co.jinear.core.repository.MediaRepository;
import co.jinear.core.service.media.fileoperation.MediaFileOperationServiceFactory;
import co.jinear.core.service.media.fileoperation.MediaFileOperationStrategy;
import co.jinear.core.service.passive.PassiveService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

import java.net.URI;
import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MediaOperationServiceTest extends BaseTest {

    private static final String MEDIA_ID = "media-1";
    private static final String BUCKET = "bucket-1";
    private static final String STORAGE_PATH = "FILE_STORAGE/TASK/task-1/TASK_FILE/key/photo.png";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private MediaRepository mediaRepository;
    @Mock
    private PassiveService passiveService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private AccessibleMediaDtoConverter accessibleMediaDtoConverter;
    @Mock
    private FileStorageProperties fileStorageProperties;
    @Mock
    private MediaFileOperationServiceFactory mediaFileOperationServiceFactory;
    @Mock
    private MediaEntityConverter mediaEntityConverter;
    @Mock
    private EntityManager entityManager;
    @Mock
    private MediaFileOperationStrategy strategy;

    private MediaOperationService mediaOperationService;

    @BeforeEach
    void setUp() {
        mediaOperationService = new MediaOperationService(
                mediaRepository,
                passiveService,
                mediaRetrieveService,
                accessibleMediaDtoConverter,
                fileStorageProperties,
                mediaFileOperationServiceFactory,
                mediaEntityConverter,
                entityManager
        );
    }

    @Test
    void should_store_file_through_the_active_strategy_and_save_the_bucket_name() {
        InitializeMediaVo vo = buildInitializeMediaVo();
        Media media = new Media();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        MediaInitializeResultVo resultVo = new MediaInitializeResultVo();
        resultVo.setBucketName(BUCKET);
        when(fileStorageProperties.getActiveFileStorageType()).thenReturn(MediaFileProviderType.MINIO);
        when(mediaEntityConverter.mapToEntity(eq(vo), anyString(), anyString(), eq(MediaFileProviderType.MINIO), eq(MediaFileOwnershipStatusType.OWNED))).thenReturn(media);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.save(eq(vo.getFile()), eq(MediaVisibilityType.PRIVATE), anyString())).thenReturn(resultVo);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        AccessibleMediaDto result = mediaOperationService.initializeMedia(vo);

        ArgumentCaptor<String> pathCaptor = ArgumentCaptor.forClass(String.class);
        verify(strategy).save(eq(vo.getFile()), eq(MediaVisibilityType.PRIVATE), pathCaptor.capture());
        assertThat(pathCaptor.getValue()).startsWith("FILE_STORAGE/TASK/task-1/TASK_FILE/").endsWith("/photo.png");
        assertThat(media.getBucketName()).isEqualTo(BUCKET);
        assertThat(result).isSameAs(accessibleMediaDto);
        verify(mediaRepository).save(media);
    }

    @Test
    void should_not_save_media_again_when_bucket_name_did_not_change() {
        InitializeMediaVo vo = buildInitializeMediaVo();
        Media media = new Media();
        media.setBucketName(BUCKET);
        MediaInitializeResultVo resultVo = new MediaInitializeResultVo();
        resultVo.setBucketName(BUCKET);
        when(fileStorageProperties.getActiveFileStorageType()).thenReturn(MediaFileProviderType.MINIO);
        when(mediaEntityConverter.mapToEntity(eq(vo), anyString(), anyString(), eq(MediaFileProviderType.MINIO), eq(MediaFileOwnershipStatusType.OWNED))).thenReturn(media);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.save(eq(vo.getFile()), eq(MediaVisibilityType.PRIVATE), anyString())).thenReturn(resultVo);

        mediaOperationService.initializeMedia(vo);

        verify(mediaRepository, never()).save(any(Media.class));
    }

    @Test
    void should_initialize_media_and_delete_the_previous_one_of_same_file_type() {
        InitializeMediaVo vo = buildInitializeMediaVo();
        vo.setFileType(FileType.PROFILE_PIC);
        vo.setRelatedObjectId("account-1");
        vo.setOwnerId("account-1");
        AccessibleMediaDto previous = new AccessibleMediaDto();
        previous.setMediaId("previous-media");
        Media newMedia = new Media();
        Media previousMedia = new Media();
        previousMedia.setProviderType(MediaFileProviderType.MINIO);
        previousMedia.setBucketName(BUCKET);
        previousMedia.setStoragePath(STORAGE_PATH);
        MediaInitializeResultVo resultVo = new MediaInitializeResultVo();
        resultVo.setBucketName(BUCKET);
        AccessibleMediaDto newDto = new AccessibleMediaDto();
        when(mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional("account-1", FileType.PROFILE_PIC)).thenReturn(Optional.of(previous));
        when(fileStorageProperties.getActiveFileStorageType()).thenReturn(MediaFileProviderType.MINIO);
        when(mediaEntityConverter.mapToEntity(eq(vo), anyString(), anyString(), eq(MediaFileProviderType.MINIO), eq(MediaFileOwnershipStatusType.OWNED))).thenReturn(newMedia);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.save(eq(vo.getFile()), eq(MediaVisibilityType.PRIVATE), anyString())).thenReturn(resultVo);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(newMedia)).thenReturn(newDto);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull("previous-media")).thenReturn(Optional.of(previousMedia));
        when(passiveService.createSystemActionPassive("account-1")).thenReturn(PASSIVE_ID);
        when(mediaRepository.save(any(Media.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccessibleMediaDto result = mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(vo);

        assertThat(result).isSameAs(newDto);
        assertThat(previousMedia.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(strategy).remove(BUCKET, STORAGE_PATH);
    }

    @Test
    void should_not_delete_anything_when_there_is_no_previous_media_of_same_file_type() {
        InitializeMediaVo vo = buildInitializeMediaVo();
        Media newMedia = new Media();
        MediaInitializeResultVo resultVo = new MediaInitializeResultVo();
        resultVo.setBucketName(BUCKET);
        when(mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional("task-1", FileType.TASK_FILE)).thenReturn(Optional.empty());
        when(fileStorageProperties.getActiveFileStorageType()).thenReturn(MediaFileProviderType.MINIO);
        when(mediaEntityConverter.mapToEntity(eq(vo), anyString(), anyString(), eq(MediaFileProviderType.MINIO), eq(MediaFileOwnershipStatusType.OWNED))).thenReturn(newMedia);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.save(eq(vo.getFile()), eq(MediaVisibilityType.PRIVATE), anyString())).thenReturn(resultVo);

        mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(vo);

        verify(strategy, never()).remove(anyString(), anyString());
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_presign_upload_url_and_save_window_and_bucket() throws Exception {
        InitializeWaitingMediaVo vo = new InitializeWaitingMediaVo();
        vo.setOwnerId("owner-1");
        vo.setRelatedObjectId("material-1");
        vo.setMediaOwnerType(MediaOwnerType.MATERIAL);
        vo.setFileType(FileType.MATERIAL_MEDIA);
        vo.setVisibility(MediaVisibilityType.PRIVATE);
        vo.setOriginalName("report.pdf");
        vo.setContentType("application/pdf");
        vo.setFileSize(2048L);
        Media media = new Media();
        media.setMediaId(MEDIA_ID);
        media.setContentType("application/pdf");
        ZonedDateTime windowEnd = ZonedDateTime.parse("2026-03-01T10:30:00Z");
        WaitingMediaResultVo resultVo = new WaitingMediaResultVo();
        resultVo.setPresignedUrl(URI.create("https://upload.example/file").toURL());
        resultVo.setUploadWindowExpiresAt(windowEnd);
        resultVo.setBucketName(BUCKET);
        when(fileStorageProperties.getActiveFileStorageType()).thenReturn(MediaFileProviderType.GCLOUD);
        when(mediaEntityConverter.mapToEntity(eq(vo), anyString(), anyString(), eq(MediaFileProviderType.GCLOUD))).thenReturn(media);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.GCLOUD)).thenReturn(strategy);
        when(strategy.presignUrl(anyString(), eq("application/pdf"), eq(MediaVisibilityType.PRIVATE), eq(2048L))).thenReturn(resultVo);

        WaitingMediaResultDto result = mediaOperationService.initializeWaitingMediaAndGetPresignedUploadUrl(vo);

        assertThat(result.getPresignedUrl()).isEqualTo("https://upload.example/file");
        assertThat(result.getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(result.getUploadWindowExpiresAt()).isEqualTo(windowEnd);
        assertThat(media.getUploadWindowExpiresAt()).isEqualTo(windowEnd);
        assertThat(media.getBucketName()).isEqualTo(BUCKET);
    }

    @Test
    void should_delete_media_with_given_passive_and_remove_the_stored_object() {
        Media media = buildStoredMedia();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        RemoveMediaVo vo = new RemoveMediaVo();
        vo.setMediaId(MEDIA_ID);
        vo.setExistingPassiveId(PASSIVE_ID);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaRepository.save(media)).thenReturn(media);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        AccessibleMediaDto result = mediaOperationService.deleteMedia(vo);

        assertThat(media.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(result).isSameAs(accessibleMediaDto);
        verify(strategy).remove(BUCKET, STORAGE_PATH);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_create_system_passive_owned_by_responsible_account_when_no_passive_is_given() {
        Media media = buildStoredMedia();
        RemoveMediaVo vo = new RemoveMediaVo("account-1", MEDIA_ID);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaRepository.save(media)).thenReturn(media);
        when(passiveService.createSystemActionPassive("account-1")).thenReturn(PASSIVE_ID);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);

        mediaOperationService.deleteMedia(vo);

        assertThat(media.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_create_system_passive_without_owner_when_no_responsible_account_is_given() {
        Media media = buildStoredMedia();
        RemoveMediaVo vo = new RemoveMediaVo();
        vo.setMediaId(MEDIA_ID);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaRepository.save(media)).thenReturn(media);
        when(passiveService.createSystemActionPassive()).thenReturn(PASSIVE_ID);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);

        mediaOperationService.deleteMedia(vo);

        assertThat(media.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_throw_exception_when_media_to_delete_is_not_found() {
        RemoveMediaVo vo = new RemoveMediaVo("account-1", MEDIA_ID);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaOperationService.deleteMedia(vo))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(mediaFileOperationServiceFactory);
    }

    @Test
    void should_make_media_temporary_public_for_a_short_window() {
        Media media = buildStoredMedia();
        ZonedDateTime before = ZonedDateTime.now();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.makePublic(BUCKET, STORAGE_PATH)).thenReturn("public-bucket");

        mediaOperationService.updateMediaAsTemporaryPublic(MEDIA_ID);

        assertThat(media.getVisibility()).isEqualTo(MediaVisibilityType.TEMP_PUBLIC);
        assertThat(media.getPublicUntil()).isAfter(before).isBefore(before.plusSeconds(MediaOperationService.PUBLIC_WINDOW_IN_SECONDS + 5));
        assertThat(media.getBucketName()).isEqualTo("public-bucket");
    }

    @Test
    void should_make_media_private_and_clear_the_public_window() {
        Media media = buildStoredMedia();
        media.setVisibility(MediaVisibilityType.TEMP_PUBLIC);
        media.setPublicUntil(ZonedDateTime.now().plusSeconds(5));
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.makePrivate(BUCKET, STORAGE_PATH)).thenReturn(BUCKET);

        mediaOperationService.updateMediaAsPrivate(MEDIA_ID);

        assertThat(media.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        assertThat(media.getPublicUntil()).isNull();
    }

    @Test
    void should_update_visibility_to_public_without_a_public_window() {
        Media media = buildStoredMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.makePublic(BUCKET, STORAGE_PATH)).thenReturn(BUCKET);

        mediaOperationService.updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PUBLIC);

        assertThat(media.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(media.getPublicUntil()).isNull();
        verify(strategy, never()).makePrivate(anyString(), anyString());
    }

    @Test
    void should_update_visibility_to_temporary_public_with_a_public_window() {
        Media media = buildStoredMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.makePublic(BUCKET, STORAGE_PATH)).thenReturn(BUCKET);

        mediaOperationService.updateMediaVisibility(MEDIA_ID, MediaVisibilityType.TEMP_PUBLIC);

        assertThat(media.getVisibility()).isEqualTo(MediaVisibilityType.TEMP_PUBLIC);
        assertThat(media.getPublicUntil()).isAfter(ZonedDateTime.now().minusSeconds(1));
    }

    @Test
    void should_update_visibility_to_private_through_the_private_operation() {
        Media media = buildStoredMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.makePrivate(BUCKET, STORAGE_PATH)).thenReturn(BUCKET);

        mediaOperationService.updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PRIVATE);

        assertThat(media.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        verify(strategy, never()).makePublic(anyString(), anyString());
    }

    @Test
    void should_mark_late_owner_and_owned_status_when_media_is_found() {
        Media media = buildStoredMedia();
        media.setOwnershipStatus(MediaFileOwnershipStatusType.WAITING);
        when(mediaRetrieveService.retrieveEntityWithRelatedObjectIdAndMediaKey("related-1", "key-1")).thenReturn(Optional.of(media));

        mediaOperationService.updateLateOwnerIdAndOwnershipStatus("related-1", "key-1", "late-owner");

        assertThat(media.getLateOwnerId()).isEqualTo("late-owner");
        assertThat(media.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
        verify(mediaRepository).save(media);
    }

    @Test
    void should_do_nothing_when_late_owner_media_is_not_found() {
        when(mediaRetrieveService.retrieveEntityWithRelatedObjectIdAndMediaKey("related-1", "key-1")).thenReturn(Optional.empty());

        mediaOperationService.updateLateOwnerIdAndOwnershipStatus("related-1", "key-1", "late-owner");

        verifyNoInteractions(mediaRepository);
    }

    @Test
    void should_assign_private_rich_text_image_to_the_first_rich_text_that_uses_it() {
        Media media = buildStoredMedia();
        media.setOwnershipStatus(MediaFileOwnershipStatusType.WAITING);
        when(mediaRetrieveService.retrievePrivateRichTextImageEntity(MEDIA_ID)).thenReturn(Optional.of(media));

        mediaOperationService.assignPrivateRichTextImageToFirstRichText(MEDIA_ID, "rich-text-1");

        assertThat(media.getLateOwnerId()).isEqualTo("rich-text-1");
        assertThat(media.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
        verify(mediaRepository).save(media);
    }

    @Test
    void should_not_move_private_rich_text_image_to_another_rich_text() {
        Media media = buildStoredMedia();
        media.setOwnershipStatus(MediaFileOwnershipStatusType.OWNED);
        media.setLateOwnerId("rich-text-1");
        when(mediaRetrieveService.retrievePrivateRichTextImageEntity(MEDIA_ID)).thenReturn(Optional.of(media));

        mediaOperationService.assignPrivateRichTextImageToFirstRichText(MEDIA_ID, "rich-text-2");

        assertThat(media.getLateOwnerId()).isEqualTo("rich-text-1");
        verifyNoInteractions(mediaRepository);
    }

    @ParameterizedTest
    @EnumSource(value = MediaFileUploadStatusType.class, names = {"WAITING", "FAILED"})
    void should_only_store_the_visibility_when_file_is_not_uploaded_yet(MediaFileUploadStatusType uploadStatus) {
        Media media = buildStoredMedia();
        media.setUploadStatus(uploadStatus);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));

        mediaOperationService.updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PUBLIC);

        assertThat(media.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(media.getBucketName()).isEqualTo(BUCKET);
        verify(mediaRepository).save(media);
        verifyNoInteractions(mediaFileOperationServiceFactory);
    }

    @Test
    void should_mark_waiting_media_as_upload_completed_after_the_latest_row_is_locked() {
        Media media = buildWaitingMedia(ZonedDateTime.now().plusMinutes(10));
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));

        boolean completedNow = mediaOperationService.updateAsUploadCompleted(MEDIA_ID);

        assertThat(completedNow).isTrue();
        assertThat(media.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.COMPLETED);
        InOrder inOrder = Mockito.inOrder(entityManager, mediaRepository);
        inOrder.verify(entityManager).refresh(media, LockModeType.PESSIMISTIC_WRITE);
        inOrder.verify(mediaRepository).save(media);
        verifyNoInteractions(mediaFileOperationServiceFactory);
    }

    @Test
    void should_make_the_file_public_when_upload_of_public_media_is_completed() {
        Media media = buildWaitingMedia(ZonedDateTime.now().plusMinutes(10));
        media.setVisibility(MediaVisibilityType.PUBLIC);
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.makePublic(BUCKET, STORAGE_PATH)).thenReturn("public-bucket");

        mediaOperationService.updateAsUploadCompleted(MEDIA_ID);

        assertThat(media.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.COMPLETED);
        assertThat(media.getBucketName()).isEqualTo("public-bucket");
    }

    @Test
    void should_not_save_media_that_is_already_upload_completed() {
        Media media = buildStoredMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));

        boolean completedNow = mediaOperationService.updateAsUploadCompleted(MEDIA_ID);

        assertThat(completedNow).isFalse();
        verify(mediaRepository, never()).save(any(Media.class));
    }

    @Test
    void should_throw_exception_when_media_of_upload_completion_is_not_found() {
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> mediaOperationService.updateAsUploadCompleted(MEDIA_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_mark_media_as_completed_and_return_it_when_the_object_exists() {
        Media media = buildWaitingMedia(ZonedDateTime.now().plusMinutes(10));
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        givenObjectExists(true);
        when(accessibleMediaDtoConverter.mapToAccessibleMediaDto(media)).thenReturn(accessibleMediaDto);

        Optional<AccessibleMediaDto> completedMedia = mediaOperationService.checkExistenceAndUpdateStatus(MEDIA_ID);

        assertThat(completedMedia).containsSame(accessibleMediaDto);
        assertThat(media.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.COMPLETED);
        verify(mediaRepository).save(media);
    }

    @Test
    void should_mark_media_as_failed_when_object_is_missing_after_the_upload_window() {
        Media media = buildWaitingMedia(ZonedDateTime.now().minusMinutes(1));
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        givenObjectExists(false);

        Optional<AccessibleMediaDto> completedMedia = mediaOperationService.checkExistenceAndUpdateStatus(MEDIA_ID);

        assertThat(completedMedia).isEmpty();
        assertThat(media.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.FAILED);
        verify(mediaRepository).save(media);
    }

    @Test
    void should_keep_media_waiting_when_object_is_missing_inside_the_upload_window() {
        Media media = buildWaitingMedia(ZonedDateTime.now().plusMinutes(10));
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));
        givenObjectExists(false);

        Optional<AccessibleMediaDto> completedMedia = mediaOperationService.checkExistenceAndUpdateStatus(MEDIA_ID);

        assertThat(completedMedia).isEmpty();
        assertThat(media.getUploadStatus()).isEqualTo(MediaFileUploadStatusType.WAITING);
    }

    @Test
    void should_not_check_storage_when_media_is_not_waiting_anymore() {
        Media media = buildStoredMedia();
        when(mediaRepository.findByMediaIdAndPassiveIdIsNull(MEDIA_ID)).thenReturn(Optional.of(media));

        Optional<AccessibleMediaDto> completedMedia = mediaOperationService.checkExistenceAndUpdateStatus(MEDIA_ID);

        assertThat(completedMedia).isEmpty();
        verifyNoInteractions(mediaFileOperationServiceFactory);
        verify(mediaRepository, never()).save(any(Media.class));
    }

    private void givenObjectExists(boolean exists) {
        when(fileStorageProperties.getActiveFileStorageType()).thenReturn(MediaFileProviderType.MINIO);
        when(mediaFileOperationServiceFactory.getStrategy(MediaFileProviderType.MINIO)).thenReturn(strategy);
        when(strategy.doesObjectExists(BUCKET, STORAGE_PATH)).thenReturn(exists);
    }

    private Media buildWaitingMedia(ZonedDateTime uploadWindowExpiresAt) {
        Media media = buildStoredMedia();
        media.setUploadStatus(MediaFileUploadStatusType.WAITING);
        media.setUploadWindowExpiresAt(uploadWindowExpiresAt);
        return media;
    }

    private InitializeMediaVo buildInitializeMediaVo() {
        InitializeMediaVo vo = new InitializeMediaVo();
        vo.setOwnerId("owner-1");
        vo.setRelatedObjectId("task-1");
        vo.setMediaOwnerType(MediaOwnerType.TASK);
        vo.setFileType(FileType.TASK_FILE);
        vo.setVisibility(MediaVisibilityType.PRIVATE);
        vo.setFile(new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3}));
        return vo;
    }

    private Media buildStoredMedia() {
        Media media = new Media();
        media.setMediaId(MEDIA_ID);
        media.setProviderType(MediaFileProviderType.MINIO);
        media.setBucketName(BUCKET);
        media.setStoragePath(STORAGE_PATH);
        media.setUploadStatus(MediaFileUploadStatusType.COMPLETED);
        return media;
    }
}

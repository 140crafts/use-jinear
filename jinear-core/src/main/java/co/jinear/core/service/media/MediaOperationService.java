package co.jinear.core.service.media;

import co.jinear.core.config.properties.FileStorageProperties;
import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.media.MediaEntityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.*;
import co.jinear.core.repository.MediaRepository;
import co.jinear.core.service.media.fileoperation.MediaFileOperationServiceFactory;
import co.jinear.core.service.media.fileoperation.MediaFileOperationStrategy;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.FileStorageUtils;
import co.jinear.core.system.NormalizeHelper;
import co.jinear.core.system.RandomHelper;
import co.jinear.core.system.util.ContentTypeFinder;
import co.jinear.core.system.util.UrlContentInfo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.net.URL;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaOperationService {

    public static final Long PUBLIC_WINDOW_IN_SECONDS = 10L;

    private final MediaRepository mediaRepository;
    private final PassiveService passiveService;
    private final MediaRetrieveService mediaRetrieveService;
    private final AccessibleMediaDtoConverter accessibleMediaDtoConverter;
    private final FileStorageProperties fileStorageProperties;
    private final MediaFileOperationServiceFactory mediaFileOperationServiceFactory;
    private final MediaEntityConverter mediaEntityConverter;
    private final EntityManager entityManager;

    @Transactional
    public AccessibleMediaDto initializeMediaAndDeletePreviousOfSameFileType(InitializeMediaVo initializeMediaVo) {
        log.info("Initialize media and delete previous of same file type has started. initializeMediaVo: {}", initializeMediaVo);
        Optional<AccessibleMediaDto> previousMediaOptional = mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(initializeMediaVo.getRelatedObjectId(), initializeMediaVo.getFileType());
        AccessibleMediaDto initializedMedia = initializeMedia(initializeMediaVo);
        deletePreviousMediaIfExists(initializeMediaVo, previousMediaOptional);
        return initializedMedia;
    }

    @Transactional
    public AccessibleMediaDto initializeMedia(InitializeMediaVo initializeMediaVo) {
        log.info("Initialize media has started. initializeMediaVo: {}", initializeMediaVo);
        MediaFileProviderType activeFileStorageType = fileStorageProperties.getActiveFileStorageType();
        String mediaKey = RandomHelper.generateULID();
        String path = generatePath(initializeMediaVo, mediaKey);
        Media media = mediaEntityConverter.mapToEntity(initializeMediaVo, mediaKey, path, activeFileStorageType, initializeMediaVo.getOwnershipStatus());
        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(activeFileStorageType);
        MediaInitializeResultVo mediaInitializeResultVo = mediaFileOperationStrategy.save(initializeMediaVo.getFile(), initializeMediaVo.getVisibility(), path);
        updateBucketName(media, mediaInitializeResultVo.getBucketName());
        return accessibleMediaDtoConverter.mapToAccessibleMediaDto(media);
    }

    @Transactional
    public AccessibleMediaDto initializeMediaFromUrl(BaseInitializeMediaVo baseVo, URL url) {
        log.info("Initialize media from URL has started. url: {}, baseVo: {}", url, baseVo);
        MediaFileProviderType activeFileStorageType = fileStorageProperties.getActiveFileStorageType();
        String mediaKey = RandomHelper.generateULID();
        String originalName = extractFileNameFromUrl(url);

        String contentType = Optional.of(url)
                .map(ContentTypeFinder::findUrlContentInfo)
                .map(UrlContentInfo::getContentType)
                .orElse(null);

        String path = generatePath(baseVo, mediaKey, originalName);
        Media media = mediaEntityConverter.mapToEntity(baseVo, mediaKey, path, activeFileStorageType, baseVo.getOwnershipStatus(), contentType, originalName);
        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(activeFileStorageType);
        MediaInitializeResultVo mediaInitializeResultVo = mediaFileOperationStrategy.save(url, baseVo.getVisibility(), path, contentType);
        updateBucketName(media, mediaInitializeResultVo.getBucketName());
        return accessibleMediaDtoConverter.mapToAccessibleMediaDto(media);
    }

    public WaitingMediaResultDto initializeWaitingMediaAndGetPresignedUploadUrl(InitializeWaitingMediaVo initializeWaitingMediaVo) {
        log.info("Initialize waiting media has started. initializeWaitingMediaVo: {}", initializeWaitingMediaVo);
        MediaFileProviderType activeFileStorageType = fileStorageProperties.getActiveFileStorageType();

        String mediaKey = RandomHelper.generateULID();
        String path = generatePath(initializeWaitingMediaVo, mediaKey, initializeWaitingMediaVo.getOriginalName());
        Media media = mediaEntityConverter.mapToEntity(initializeWaitingMediaVo, mediaKey, path, activeFileStorageType);

        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(activeFileStorageType);
        WaitingMediaResultVo waitingMediaResultVo = mediaFileOperationStrategy.presignUrl(path, media.getContentType(), initializeWaitingMediaVo.getVisibility(), initializeWaitingMediaVo.getFileSize());

        updateUploadWindowExpiresAt(media, waitingMediaResultVo.getUploadWindowExpiresAt());
        updateBucketName(media, waitingMediaResultVo.getBucketName());

        return WaitingMediaResultDto
                .builder()
                .presignedUrl(waitingMediaResultVo.getPresignedUrl().toString())
                .mediaId(media.getMediaId())
                .uploadWindowExpiresAt(waitingMediaResultVo.getUploadWindowExpiresAt())
                .build();
    }

    @Transactional
    public AccessibleMediaDto deleteMedia(RemoveMediaVo removeMediaVo) {
        log.info("Delete media has started for removeMediaVo: {}", removeMediaVo);
        Media media = retrieveMedia(removeMediaVo.getMediaId());
        String passiveId = Optional.of(removeMediaVo)
                .map(RemoveMediaVo::getExistingPassiveId)
                .orElseGet(() ->
                        Optional.of(removeMediaVo)
                                .map(RemoveMediaVo::getResponsibleAccountId)
                                .map(passiveService::createSystemActionPassive)
                                .orElseGet(passiveService::createSystemActionPassive));
        media.setPassiveId(passiveId);
        Media saved = mediaRepository.save(media);
        log.info("Delete media entity saved. passiveId: {}, mediaId: {}", passiveId, saved.getMediaId());
        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(media.getProviderType());
        mediaFileOperationStrategy.remove(media.getBucketName(), media.getStoragePath());
        return accessibleMediaDtoConverter.mapToAccessibleMediaDto(saved);
    }

    @Transactional
    public void updateMediaAsTemporaryPublic(String mediaId) {
        ZonedDateTime publicUntil = ZonedDateTime.now().plusSeconds(PUBLIC_WINDOW_IN_SECONDS);
        log.info("Update media as temporary public has started. mediaId: {}, publicUntil: {}", mediaId, publicUntil);
        Media media = retrieveMedia(mediaId);
        media.setVisibility(MediaVisibilityType.TEMP_PUBLIC);
        media.setPublicUntil(publicUntil);
        mediaRepository.save(media);

        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(media.getProviderType());
        String newBucketName = mediaFileOperationStrategy.makePublic(media.getBucketName(), media.getStoragePath());
        updateBucketName(media, newBucketName);
    }

    @Transactional
    public void updateMediaAsPrivate(String mediaId) {
        log.info("Update media as private has started. mediaId: {}", mediaId);
        Media media = retrieveMedia(mediaId);
        media.setVisibility(MediaVisibilityType.PRIVATE);
        media.setPublicUntil(null);
        mediaRepository.save(media);

        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(media.getProviderType());
        String newBucketName = mediaFileOperationStrategy.makePrivate(media.getBucketName(), media.getStoragePath());
        updateBucketName(media, newBucketName);
    }

    @Transactional
    public void updateMediaVisibility(String mediaId, MediaVisibilityType mediaVisibilityType) {
        log.info("Update media visibility has started. mediaId: {}, mediaVisibilityType: {}", mediaId, mediaVisibilityType);
        Media media = retrieveLatestMediaAndLock(mediaId);
        media.setVisibility(mediaVisibilityType);
        Optional.ofNullable(mediaVisibilityType)
                .filter(MediaVisibilityType.TEMP_PUBLIC::equals)
                .map(tempPublic -> ZonedDateTime.now().plusSeconds(PUBLIC_WINDOW_IN_SECONDS))
                .ifPresentOrElse(media::setPublicUntil, () -> media.setPublicUntil(null));
        mediaRepository.save(media);
        if (!isUploadCompleted(media)) {
            log.info("File is not uploaded yet. Visibility is applied to the file when its upload is completed. mediaId: {}", mediaId);
            return;
        }

        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(media.getProviderType());
        String newBucketName = MediaVisibilityType.PRIVATE.equals(mediaVisibilityType) ? mediaFileOperationStrategy.makePrivate(media.getBucketName(), media.getStoragePath()) : mediaFileOperationStrategy.makePublic(media.getBucketName(), media.getStoragePath());
        updateBucketName(media, newBucketName);
    }

    public void updateLateOwnerIdAndOwnershipStatus(String relatedObjectId, String mediaKey, String lateOwnerId) {
        log.info("Update late owner id and ownership status has started. relatedObjectId: {}, mediaKey: {}, lateOwnerId: {}", relatedObjectId, mediaKey, lateOwnerId);
        mediaRetrieveService.retrieveEntityWithRelatedObjectIdAndMediaKey(relatedObjectId, mediaKey)
                .ifPresent(media -> {
                    log.info("Media found updating.");
                    media.setLateOwnerId(lateOwnerId);
                    media.setOwnershipStatus(MediaFileOwnershipStatusType.OWNED);
                    mediaRepository.save(media);
                });
    }

    public void assignPrivateRichTextImageToFirstRichText(String mediaId, String richTextId) {
        log.info("Assign private rich text image to first rich text has started. mediaId: {}, richTextId: {}", mediaId, richTextId);
        mediaRetrieveService.retrievePrivateRichTextImageEntity(mediaId)
                .filter(media -> MediaFileOwnershipStatusType.WAITING.equals(media.getOwnershipStatus()))
                .ifPresent(media -> {
                    media.setLateOwnerId(richTextId);
                    media.setOwnershipStatus(MediaFileOwnershipStatusType.OWNED);
                    mediaRepository.save(media);
                });
    }

    @Transactional
    public boolean updateAsUploadCompleted(String mediaId) {
        log.info("Update as upload completed has started. mediaId: {}", mediaId);
        Media media = retrieveLatestMediaAndLock(mediaId);
        if (isUploadCompleted(media)) {
            log.info("Upload is already completed. mediaId: {}", mediaId);
            return false;
        }
        completeUpload(media);
        return true;
    }

    @Transactional
    public Optional<AccessibleMediaDto> checkExistenceAndUpdateStatus(String mediaId) {
        log.info("Check existence and update status has started. mediaId: {}", mediaId);
        Media media = retrieveLatestMediaAndLock(mediaId);
        if (!MediaFileUploadStatusType.WAITING.equals(media.getUploadStatus())) {
            log.info("Media is not waiting for upload anymore. uploadStatus: {}", media.getUploadStatus());
            return Optional.empty();
        }
        MediaFileProviderType activeFileStorageType = fileStorageProperties.getActiveFileStorageType();
        MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(activeFileStorageType);
        boolean mediaExists = mediaFileOperationStrategy.doesObjectExists(media.getBucketName(), media.getStoragePath());
        ZonedDateTime uploadWindowExpiresAt = media.getUploadWindowExpiresAt();
        log.info("mediaExists: {}, uploadWindowExpiresAt: {}", mediaExists, uploadWindowExpiresAt);
        if (mediaExists) {
            completeUpload(media);
            AccessibleMediaDto completedMedia = accessibleMediaDtoConverter.mapToAccessibleMediaDto(media);
            return Optional.of(completedMedia);
        }
        if (ZonedDateTime.now().isAfter(uploadWindowExpiresAt)) {
            log.info("Updating upload status as failed.");
            media.setUploadStatus(MediaFileUploadStatusType.FAILED);
            mediaRepository.save(media);
        }
        return Optional.empty();
    }

    private void completeUpload(Media media) {
        log.info("Updating upload status as completed. mediaId: {}", media.getMediaId());
        media.setUploadStatus(MediaFileUploadStatusType.COMPLETED);
        mediaRepository.save(media);
        if (MediaVisibilityType.PUBLIC.equals(media.getVisibility())) {
            MediaFileOperationStrategy mediaFileOperationStrategy = mediaFileOperationServiceFactory.getStrategy(media.getProviderType());
            String newBucketName = mediaFileOperationStrategy.makePublic(media.getBucketName(), media.getStoragePath());
            updateBucketName(media, newBucketName);
        }
    }

    private boolean isUploadCompleted(Media media) {
        return MediaFileUploadStatusType.COMPLETED.equals(media.getUploadStatus());
    }

    private void deletePreviousMediaIfExists(InitializeMediaVo initializeMediaVo, Optional<AccessibleMediaDto> previousMediaOptional) {
        previousMediaOptional.map(internalMediaDto -> {
                    RemoveMediaVo removeMediaVo = new RemoveMediaVo();
                    removeMediaVo.setMediaId(internalMediaDto.getMediaId());
                    removeMediaVo.setResponsibleAccountId(initializeMediaVo.getOwnerId());
                    return removeMediaVo;
                })
                .ifPresent(this::deleteMedia);
    }

    private Media retrieveMedia(String mediaId) {
        return mediaRepository.findByMediaIdAndPassiveIdIsNull(mediaId).orElseThrow(NotFoundException::new);
    }

    private Media retrieveLatestMediaAndLock(String mediaId) {
        Media media = retrieveMedia(mediaId);
        entityManager.refresh(media, LockModeType.PESSIMISTIC_WRITE);
        return media;
    }

    private void updateBucketName(Media media, String bucketName) {
        if (!StringUtils.equals(bucketName, media.getBucketName())) {
            media.setBucketName(bucketName);
            mediaRepository.save(media);
        }
    }

    private void updateUploadWindowExpiresAt(Media media, ZonedDateTime uploadWindowExpiresAt) {
        media.setUploadWindowExpiresAt(uploadWindowExpiresAt);
        mediaRepository.save(media);
    }

    private String generatePath(InitializeMediaVo initializeMediaVo, String mediaKey) {
        String originalName = Optional.of(initializeMediaVo)
                .map(InitializeMediaVo::getFile)
                .map(MultipartFile::getOriginalFilename)
                .map(NormalizeHelper::normalizeUsernameReplaceSpaces)
                .orElse(UUID.randomUUID().toString());
        return generatePath(initializeMediaVo, mediaKey, originalName);
    }

    private String generatePath(BaseInitializeMediaVo baseInitializeMediaVo, String mediaKey, String originalName) {
        return FileStorageUtils.generatePath(baseInitializeMediaVo.getMediaOwnerType(), baseInitializeMediaVo.getRelatedObjectId(), baseInitializeMediaVo.getFileType(), mediaKey, originalName);
    }

    private String extractFileNameFromUrl(URL url) {
        String path = url.getPath();
        int lastSlash = path.lastIndexOf("/");
        String name = lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
        return name.isEmpty() ? UUID.randomUUID().toString() : NormalizeHelper.normalizeUsernameReplaceSpaces(name);
    }
}

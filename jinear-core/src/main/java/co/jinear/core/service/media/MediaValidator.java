package co.jinear.core.service.media;

import co.jinear.core.config.properties.FileStorageProperties;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.system.gcloud.vision.CloudVision;
import co.jinear.core.system.gcloud.vision.GVisionApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaValidator {

    private static final String COVER_IMAGE_TYPE_OR_SIZE_NOT_VALID_MESSAGE_KEY = "media.cover-image.type-or-size-not-valid";
    private static final Set<String> COVER_IMAGE_CONTENT_TYPES = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_GIF_VALUE, "image/webp");
    private static final int MAX_COVER_IMAGE_SIZE_IN_MB = 10;
    private static final long MAX_COVER_IMAGE_SIZE_IN_BYTES = MAX_COVER_IMAGE_SIZE_IN_MB * 1024L * 1024L;

    private final FileStorageProperties fileStorageProperties;

    public void validateForSafeImage(MultipartFile file) {
        if (Boolean.TRUE.equals(fileStorageProperties.getExplicitContentCheckEnabled()) && containsExplicitContent(file)) {
            log.info("File contains explicit content.");
            throw new BusinessException("media.explicit.content");
        }
    }

    public void validateCoverImageTypeAndSize(MultipartFile file) {
        if (!hasCoverImageContentType(file) || file.getSize() > MAX_COVER_IMAGE_SIZE_IN_BYTES) {
            log.info("Cover image type or size is not valid. contentType: {}, size: {}", file.getContentType(), file.getSize());
            throw new BusinessException(COVER_IMAGE_TYPE_OR_SIZE_NOT_VALID_MESSAGE_KEY, MAX_COVER_IMAGE_SIZE_IN_MB);
        }
    }

    private boolean hasCoverImageContentType(MultipartFile file) {
        return Optional.of(file)
                .map(MultipartFile::getContentType)
                .filter(COVER_IMAGE_CONTENT_TYPES::contains)
                .isPresent();
    }

    private boolean containsExplicitContent(MultipartFile file) {
        log.info("Contains explicit content for file has started.");
        GVisionApiResponse visionApiResponse = CloudVision.analyzeImage(file);
        log.info("Contains explicit content for file has finished. visionApiResponse: {}", visionApiResponse);
        return !visionApiResponse.getIsSafe();
    }
}
